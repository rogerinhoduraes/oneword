package com.oneword.rsvp.core

import java.text.Normalizer

/**
 * Limpa texto bruto (livro, PDF, artigo) e divide em palavras para o leitor RSVP.
 * Porte fiel de `TextParser.swift` do app iOS: mesmas regras de hifenização, parágrafos e ruído.
 */
object TextParser {

    data class Parsed(val cleanedText: String, val words: List<String>)

    private val dehyphenRegex = Regex("(\\p{L})[-‐‑–][ \\t]*\\n+[ \\t]*(\\p{L})")
    private const val NOISE_CHARS = "-–—•·~_|=+*^`¬"

    fun parse(rawText: String): Parsed {
        val cleaned = cleanText(rawText)
        return Parsed(cleaned, tokenizeWords(cleaned))
    }

    fun cleanText(rawText: String): String {
        if (rawText.isEmpty()) return ""
        var text = Normalizer.normalize(rawText, Normalizer.Form.NFC)
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .replace(" ", " ")
            .replace("​", "")
        text = dehyphenRegex.replace(text, "$1$2")

        val paragraphs = text.split("\n\n").mapNotNull { paragraph ->
            val trimmed = paragraph.trim()
            if (trimmed.isEmpty()) return@mapNotNull null
            val buffer = StringBuilder()
            for (line in trimmed.split("\n")) {
                val cleanLine = line.trim { it == ' ' || it == '\t' }
                if (cleanLine.isEmpty()) continue
                if (buffer.isEmpty()) {
                    buffer.append(cleanLine)
                } else if (cleanLine.startsWith("—") || cleanLine.startsWith("- ") || cleanLine.startsWith("•")) {
                    buffer.append('\n').append(cleanLine)
                } else {
                    buffer.append(' ').append(cleanLine)
                }
            }
            buffer.toString()
        }
        return paragraphs.joinToString("\n\n")
    }

    fun tokenizeWords(text: String): List<String> {
        if (text.isEmpty()) return emptyList()
        // \s da JVM não cobre espaços Unicode (ex.: U+2003); \p{Z} completa, como o .whitespacesAndNewlines do Swift.
        return text.split(Regex("[\\s\\p{Z}]+"))
            .filter { it.isNotEmpty() && !isNoiseArtifact(it) }
    }

    private fun isNoiseArtifact(token: String): Boolean = token.all { it in NOISE_CHARS }
}
