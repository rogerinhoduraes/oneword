package com.oneword.rsvp.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Uma sessão de leitura já encerrada. */
data class SessionRecord(val startedAt: Instant, val durationSeconds: Double, val wordsRead: Int)

data class StatsSummary(
    val totalWords: Int,
    val totalSeconds: Double,
    val averageWpm: Int,
    val sessions: Int,
    val streakDays: Int,
    /** Tempo poupado em relação a ler a 200 palavras por minuto (mesma linha de base do iOS). */
    val timeSavedSeconds: Double,
)

/** Palavras lidas num dia, para o gráfico. */
data class DayTotal(val date: LocalDate, val words: Int)

object ReadingStats {
    const val BASELINE_WPM = 200

    fun summarize(sessions: List<SessionRecord>, today: LocalDate, zone: ZoneId): StatsSummary {
        val words = sessions.sumOf { it.wordsRead }
        val seconds = sessions.sumOf { it.durationSeconds }
        val avg = if (seconds > 0) (words / (seconds / 60.0)).toInt() else 0
        val baseline = words / BASELINE_WPM.toDouble() * 60.0
        return StatsSummary(
            totalWords = words,
            totalSeconds = seconds,
            averageWpm = avg,
            sessions = sessions.size,
            streakDays = streak(sessions.map { it.startedAt.atZone(zone).toLocalDate() }.toSet(), today),
            timeSavedSeconds = (baseline - seconds).coerceAtLeast(0.0),
        )
    }

    /** Dias seguidos com leitura terminando hoje (ou ontem, se ainda não leu hoje). */
    fun streak(days: Set<LocalDate>, today: LocalDate): Int {
        var day = if (today in days) today else today.minusDays(1)
        var count = 0
        while (day in days) {
            count++
            day = day.minusDays(1)
        }
        return count
    }

    /** Exatamente [days] dias terminando hoje, do mais antigo ao mais novo; dias sem leitura valem 0. */
    fun lastDays(sessions: List<SessionRecord>, today: LocalDate, zone: ZoneId, days: Int = 7): List<DayTotal> {
        val byDay = sessions.groupBy { it.startedAt.atZone(zone).toLocalDate() }
        return (days - 1 downTo 0).map { back ->
            val date = today.minusDays(back.toLong())
            DayTotal(date, byDay[date].orEmpty().sumOf { it.wordsRead })
        }
    }
}
