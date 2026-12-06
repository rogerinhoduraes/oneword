package com.oneword.rsvp.core

/** Palavra dividida em antes / letra de foco / depois do ponto ótimo de reconhecimento (ORP). */
data class OrpSplit(val prefix: String, val focal: String, val suffix: String, val focalIndex: Int)

/** Porte de `ORPHelper.swift`: mesmas faixas de índice por comprimento da palavra. */
object Orp {

    fun index(length: Int): Int = when {
        length <= 1 -> 0
        length <= 5 -> 1
        length <= 9 -> 2
        length <= 13 -> 3
        else -> 4
    }

    fun split(word: String): OrpSplit {
        if (word.isEmpty()) return OrpSplit("", " ", "", 0)
        // Trabalha com code points para não partir emojis ou letras fora do plano básico.
        val cps = word.codePoints().toArray()
        val i = minOf(index(cps.size), cps.size - 1)
        fun str(from: Int, to: Int) = String(cps, from, to - from)
        return OrpSplit(str(0, i), str(i, i + 1), str(i + 1, cps.size), i)
    }
}
