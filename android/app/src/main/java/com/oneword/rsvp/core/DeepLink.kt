package com.oneword.rsvp.core

import java.net.URI
import java.net.URLDecoder

/** O que chegou de fora (extensão do Chrome, outro app) para virar leitura. */
sealed interface IntakeRequest {
    /** Texto pronto para ler; não acessa a rede. */
    data class ReadText(val title: String?, val text: String) : IntakeRequest

    /**
     * Página da web para baixar. [needsConfirmation] é true quando veio de um link `oneword://`,
     * que qualquer site pode disparar: o app pergunta antes de acessar a rede.
     */
    data class OpenUrl(val url: String, val needsConfirmation: Boolean) : IntakeRequest
}

/**
 * Lê links `oneword://` no mesmo formato do app iOS:
 * - `oneword://read?text=…&title=…`
 * - `oneword://open?url=…` (ou `import`), também aceitando `text`/`title` no lugar de `url`.
 */
object DeepLink {

    private const val MAX_TEXT_CHARS = 2_000_000

    fun parse(link: String): IntakeRequest? {
        val uri = runCatching { URI(link) }.getOrNull() ?: return null
        if (!uri.scheme.equals("oneword", ignoreCase = true)) return null

        val action = (uri.host ?: uri.path.orEmpty()).trim('/').lowercase()
        val params = queryParams(uri.rawQuery)
        fun param(name: String) = params[name.lowercase()]?.takeIf { it.isNotBlank() }

        val text = param("text")?.take(MAX_TEXT_CHARS)
        val title = param("title")?.trim()?.take(200)

        return when (action) {
            "read" -> text?.let { IntakeRequest.ReadText(title, it) }
            "open", "import" -> {
                val url = param("url")?.let(::safeWebUrl)
                when {
                    url != null -> IntakeRequest.OpenUrl(url, needsConfirmation = true)
                    text != null -> IntakeRequest.ReadText(title, text)
                    else -> null
                }
            }
            else -> null
        }
    }

    /**
     * Só aceita páginas web públicas; `http` vira `https` porque o app não faz tráfego sem criptografia.
     * Recusa host local/privado (checagem só do host literal, sem DNS) para um link não alcançar a rede do usuário.
     */
    fun safeWebUrl(raw: String): String? {
        val uri = runCatching { URI(raw.trim()) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null
        val host = uri.host
        if (host.isNullOrBlank() || isLocalHost(host)) return null
        return if (scheme == "http") "https" + raw.trim().substring(4) else raw.trim()
    }

    private fun isLocalHost(rawHost: String): Boolean {
        val host = rawHost.trim('[', ']').trimEnd('.').lowercase()
        if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local") || host.endsWith(".internal")) return true
        if (':' in host) { // IPv6 literal: o parser do Java não consulta DNS e converte ::ffff:a.b.c.d em IPv4
            val addr = runCatching { java.net.InetAddress.getByName(host) }.getOrNull() ?: return true
            val b = addr.address
            return addr.isLoopbackAddress || addr.isAnyLocalAddress || addr.isLinkLocalAddress ||
                addr.isSiteLocalAddress || addr.isMulticastAddress ||
                (b.size == 16 && (b[0].toInt() and 0xFE) == 0xFC) || (b.size == 4 && isPrivateV4(b))
        }
        // Host só de dígitos/hex/pontos é IPv4 (o resolvedor aceita octal, hex e formas curtas): só vale o decimal canônico.
        if (host.matches(Regex("[0-9a-fx.]+")) && host.any { it.isDigit() }) {
            val o = host.split('.')
            if (o.size != 4 || o.any { !it.matches(Regex("0|[1-9][0-9]{0,2}")) || it.toInt() > 255 }) return true
            return isPrivateV4(ByteArray(4) { o[it].toInt().toByte() })
        }
        return false
    }

    private fun isPrivateV4(b: ByteArray): Boolean {
        val a = b[0].toInt() and 0xFF
        val c = b[1].toInt() and 0xFF
        return a == 0 || a == 127 || a == 10 || a == 172 && c in 16..31 || a == 192 && c == 168 ||
            a == 169 && c == 254 || a == 100 && c in 64..127
    }

    /** Encontra a primeira URL web dentro de um texto compartilhado, se o texto for só um link. */
    fun sharedUrl(sharedText: String): String? {
        val t = sharedText.trim()
        if (t.contains(Regex("\\s"))) return null
        return safeWebUrl(t)
    }

    private fun queryParams(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrEmpty()) return emptyMap()
        return rawQuery.split('&').mapNotNull { pair ->
            val i = pair.indexOf('=')
            if (i <= 0) return@mapNotNull null
            val key = decode(pair.substring(0, i)).lowercase()
            key to decode(pair.substring(i + 1))
        }.toMap()
    }

    private fun decode(s: String) = runCatching { URLDecoder.decode(s, "UTF-8") }.getOrDefault(s)
}
