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

    /** Só aceita páginas web; `http` vira `https` porque o app não faz tráfego sem criptografia. */
    fun safeWebUrl(raw: String): String? {
        val uri = runCatching { URI(raw.trim()) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null
        if (uri.host.isNullOrBlank()) return null
        return if (scheme == "http") "https" + raw.trim().substring(4) else raw.trim()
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
