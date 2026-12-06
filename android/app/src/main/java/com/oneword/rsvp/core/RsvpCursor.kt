package com.oneword.rsvp.core

/**
 * Posição de leitura dentro da lista de palavras. Porte da navegação de `RSVPEngine.swift`
 * (avançar, voltar 10, pular frase, voltar frase); o relógio fica no ViewModel.
 */
class RsvpCursor(val words: List<String>, startIndex: Int = 0) {

    var index: Int = startIndex.coerceIn(0, words.size)
        private set

    val currentWord: String get() = words.getOrNull(index) ?: ""
    val isCompleted: Boolean get() = index >= words.size
    val progress: Float get() = if (words.isEmpty()) 0f else index.toFloat() / words.size

    fun seek(to: Int) {
        index = to.coerceIn(0, words.size)
    }

    fun stepForward(count: Int = 1) = seek(index + count)

    fun stepBackward(count: Int = 10) = seek(index - count)

    fun advanceSentence() {
        if (words.isEmpty()) return
        for (i in index until words.size) {
            if (words[i].lastOrNull() in TERMINATORS) {
                seek(i + 1)
                return
            }
        }
        seek(words.size)
    }

    fun rewindSentence() {
        if (words.isEmpty()) return
        var i = maxOf(0, index - 2)
        while (i > 0) {
            if (words[i].lastOrNull() in TERMINATORS) {
                seek(i + 1)
                return
            }
            i--
        }
        seek(0)
    }

    private companion object {
        val TERMINATORS = setOf('.', '!', '?')
    }
}
