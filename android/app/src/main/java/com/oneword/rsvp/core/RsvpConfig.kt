package com.oneword.rsvp.core

/**
 * Velocidade e pausas do leitor. Porte de `RSVPConfiguration.swift` (sem Smart WPM, speed ramp e chunks,
 * que ficam para uma versão futura do Android).
 */
data class RsvpConfig(
    val wpm: Int = DEFAULT_WPM,
    val strongPunctuationExtraDelay: Double = 0.250,
    val mediumPunctuationExtraDelay: Double = 0.120,
    val longWordExtraDelay: Double = 0.050,
    val enableDynamicPauses: Boolean = true,
) {
    init {
        require(wpm in MIN_WPM..MAX_WPM) { "wpm fora da faixa: $wpm" }
    }

    val baseInterval: Double get() = 60.0 / wpm

    /** Duração em segundos de uma palavra, somando a pausa conforme a pontuação final. */
    fun duration(word: String, isEndOfParagraph: Boolean = false): Double {
        var interval = baseInterval
        if (!enableDynamicPauses || word.isEmpty()) return interval

        val trimmed = word.trim { it == ' ' || it == '\t' }
        val last = trimmed.lastOrNull() ?: return interval

        if (isEndOfParagraph || word.contains('\n')) {
            interval += strongPunctuationExtraDelay * 1.5
        } else if (last == '.' || last == '!' || last == '?' || trimmed.endsWith("...") || trimmed.endsWith("…")) {
            interval += strongPunctuationExtraDelay
        } else if (last == ',' || last == ';' || last == ':' || last == '—') {
            interval += mediumPunctuationExtraDelay
        }

        if (trimmed.codePointCount(0, trimmed.length) > 10) {
            interval += longWordExtraDelay
        }
        return interval
    }

    fun durationMillis(word: String): Long = (duration(word) * 1000).toLong()

    companion object {
        const val MIN_WPM = 100
        const val MAX_WPM = 1000
        const val DEFAULT_WPM = 300
        fun clampWpm(wpm: Int) = wpm.coerceIn(MIN_WPM, MAX_WPM)
    }
}
