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
        if (':' in host) { // IPv6 literal: ::1, fc00::/7, fe80::/10, ::ffff:a.b.c.d
            if (host == "::1" || host == "::") return true
            val first = host.substringBefore(':').toIntOrNull(16) ?: return host.startsWith("::ffff:")
            return (first and 0xFE00) == 0xFC00 || (first and 0xFFC0) == 0xFE80
        }
        if (host.all { it.isDigit() }) return true // forma numérica única (ex.: 2130706433), resolvida como IPv4
        val o = host.split('.').map { it.toIntOrNull() ?: return false }
        if (o.size != 4) return false
        return o[0] == 127 || o[0] == 10 || o[0] == 0 && o[1] == 0 && o[2] == 0 && o[3] == 0 ||
            o[0] == 172 && o[1] in 16..31 || o[0] == 192 && o[1] == 168 || o[0] == 169 && o[1] == 254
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
