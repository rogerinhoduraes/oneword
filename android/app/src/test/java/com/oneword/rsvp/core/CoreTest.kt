package com.oneword.rsvp.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** Mesmos casos de `OneWordTests.swift`, para o Android ler igual ao iPhone. */
class CoreTest {

    @Test fun dehyphenation() {
        val (cleaned, words) = TextParser.parse("Este é um texto com desen-\nvolvimento de software e carac-\nterísticas importantes.")
        assertTrue(cleaned.contains("desenvolvimento"))
        assertTrue(cleaned.contains("características"))
        assertFalse(cleaned.contains("desen-"))
        assertFalse(cleaned.contains("carac-"))
        assertTrue("desenvolvimento" in words)
        assertTrue("características" in words)
    }

    @Test fun artificialLineBreaks() {
        val raw = "A leitura RSVP projeta palavras no centro\nda tela para eliminar movimentos sacádicos dos olhos.\n\n" +
            "Este é um segundo parágrafo independente que deve\nmanter sua separação do anterior."
        val (cleaned, words) = TextParser.parse(raw)
        val paragraphs = cleaned.split("\n\n")
        assertEquals(2, paragraphs.size)
        assertEquals("A leitura RSVP projeta palavras no centro da tela para eliminar movimentos sacádicos dos olhos.", paragraphs[0])
        assertTrue("olhos." in words)
        assertTrue("anterior." in words)
    }

    @Test fun noiseFiltering() {
        val words = TextParser.parse("Palavra um — •\n-\nPalavra dois!").words
        assertEquals(listOf("Palavra", "um", "Palavra", "dois!"), words)
    }

    @Test fun unicodeSpacesSplitWords() {
        assertEquals(listOf("um", "dois", "três"), TextParser.tokenizeWords("um dois três"))
    }

    @Test fun durations() {
        val c = RsvpConfig(wpm = 300)
        assertEquals(0.200, c.baseInterval, 0.001)
        assertEquals(0.200, c.duration("leitura"), 0.001)
        assertEquals(0.320, c.duration("atenção,"), 0.001)
        assertEquals(0.450, c.duration("fim."), 0.001)
        assertEquals(0.500, c.duration("compreensão."), 0.001)
        assertEquals(0.450, c.duration("rápido!"), 0.001)
        assertEquals(0.450, c.duration("entendeu?"), 0.001)
        assertEquals(0.200, c.copy(enableDynamicPauses = false).duration("entendeu?"), 0.001)
    }

    @Test fun orp() {
        val single = Orp.split("a")
        assertEquals("", single.prefix)
        assertEquals("a", single.focal)
        assertEquals("", single.suffix)
        val word = Orp.split("leitura")
        assertEquals("le", word.prefix)
        assertEquals("i", word.focal)
        assertEquals("tura", word.suffix)
        assertEquals(2, word.focalIndex)
    }

    @Test fun progressClamping() {
        val c = RsvpCursor(listOf("Um", "dois", "três", "quatro", "cinco."))
        c.seek(2)
        assertEquals("três", c.currentWord)
        assertEquals(0.4f, c.progress, 0.0001f)
        c.stepForward(2)
        assertEquals("cinco.", c.currentWord)
        c.stepForward(10)
        assertEquals(5, c.index)
        assertTrue(c.isCompleted)
        c.stepBackward(20)
        assertEquals(0, c.index)
        assertEquals("Um", c.currentWord)
    }

    @Test fun sentenceNavigation() {
        val c = RsvpCursor(listOf("Primeira", "frase", "aqui.", "Segunda", "frase", "começa", "agora!", "Terceira", "pergunta", "final?"))
        c.advanceSentence(); assertEquals(3, c.index)
        c.advanceSentence(); assertEquals(7, c.index)
        c.rewindSentence(); assertEquals(3, c.index)
        c.rewindSentence(); assertEquals(0, c.index)
    }

    @Test fun enginePlaybackControls() {
        val c = RsvpCursor(listOf("O", "método", "RSVP", "funciona.", "Ele", "projeta", "palavras", "sequenciais,", "permitindo", "leitura", "veloz!"))
        c.stepForward(); assertEquals("método", c.currentWord)
        c.advanceSentence(); assertEquals("Ele", c.currentWord)
        c.advanceSentence(); assertEquals(11, c.index); assertTrue(c.isCompleted)
        c.rewindSentence(); assertEquals("Ele", c.currentWord)
        c.stepBackward(10); assertEquals("O", c.currentWord)
    }

    @Test fun stats() {
        val today = LocalDate.of(2026, 12, 6)
        val noon = today.atTime(12, 0).toInstant(ZoneOffset.UTC)
        val sessions = listOf(
            SessionRecord(noon, 60.0, 400),
            SessionRecord(noon.minusSeconds(86_400), 60.0, 300),
        )
        val s = ReadingStats.summarize(sessions, today, ZoneOffset.UTC)
        assertEquals(700, s.totalWords)
        assertEquals(120.0, s.totalSeconds, 0.001)
        assertEquals(90.0, s.timeSavedSeconds, 0.001) // 700 palavras a 200 ppm = 210 s; leu em 120 s
        assertEquals(350, s.averageWpm)
        assertEquals(2, s.streakDays)
    }

    @Test fun streakSurvivesUntilEndOfToday() {
        val today = LocalDate.of(2026, 12, 6)
        assertEquals(2, ReadingStats.streak(setOf(today.minusDays(1), today.minusDays(2)), today))
        assertEquals(0, ReadingStats.streak(setOf(today.minusDays(2)), today))
    }

    @Test fun deepLinkRecusaHostLocalOuPrivado() {
        val recusados = listOf(
            "http://localhost/x", "https://app.localhost/x", "https://impressora.local/x", "https://api.internal/x",
            "http://127.0.0.1/x", "http://127.1.2.3:8080/x", "http://10.0.0.5/x", "http://172.16.0.1/x",
            "http://172.31.255.1/x", "http://192.168.0.1/x", "http://169.254.169.254/x", "http://0.0.0.0/x",
            "http://[::1]/x", "http://[fc00::1]/x", "http://[fd12:3456::1]/x", "http://[fe80::1]/x",
            "http://[::ffff:127.0.0.1]/x", "http://2130706433/x", "http://[0:0:0:0:0:ffff:7f00:1]/x", "http://0177.0.0.1/x",
            "http://0x7f.0.0.1/x", "http://127.1/x", "http://100.64.0.1/x", "http://0.1.2.3/x",
        )
        for (u in recusados) {
            assertEquals(u, null, DeepLink.safeWebUrl(u))
            assertEquals(u, null, DeepLink.parse("oneword://open?url=" + java.net.URLEncoder.encode(u, "UTF-8")))
        }
        assertEquals("https://172.32.0.1/x", DeepLink.safeWebUrl("http://172.32.0.1/x"))
        assertEquals("https://exemplo.com/x", DeepLink.safeWebUrl("http://exemplo.com/x"))
        assertEquals("https://[2606:4700::1111]/x", DeepLink.safeWebUrl("https://[2606:4700::1111]/x"))
    }

    @Test fun deepLinks() {
        assertEquals(
            IntakeRequest.ReadText("Título", "olá mundo"),
            DeepLink.parse("oneword://read?text=ol%C3%A1+mundo&title=T%C3%ADtulo"),
        )
        assertEquals(
            IntakeRequest.OpenUrl("https://exemplo.com/a?b=1", needsConfirmation = true),
            DeepLink.parse("oneword://open?url=http%3A%2F%2Fexemplo.com%2Fa%3Fb%3D1"),
        )
        assertEquals(null, DeepLink.parse("oneword://open?url=file%3A%2F%2F%2Fetc%2Fpasswd"))
        assertEquals(null, DeepLink.parse("oneword://open?url=javascript%3Aalert(1)"))
        assertEquals(null, DeepLink.parse("https://exemplo.com"))
        assertEquals(null, DeepLink.parse("oneword://apagar?text=x"))
    }

    @Test fun sharedUrlOnlyWhenTextIsJustALink() {
        assertEquals("https://exemplo.com/x", DeepLink.sharedUrl("  https://exemplo.com/x \n"))
        assertEquals(null, DeepLink.sharedUrl("veja isto https://exemplo.com/x"))
    }

    @Test
    fun lastDaysFillsGapsOldestFirst() {
        val zone = ZoneId.of("UTC")
        val today = LocalDate.of(2026, 12, 6)
        val s = listOf(
            SessionRecord(today.atStartOfDay(zone).toInstant().plusSeconds(60), 60.0, 100),
            SessionRecord(today.atStartOfDay(zone).toInstant().plusSeconds(120), 60.0, 50),
            SessionRecord(today.minusDays(2).atStartOfDay(zone).toInstant(), 60.0, 30),
            SessionRecord(today.minusDays(9).atStartOfDay(zone).toInstant(), 60.0, 999),
        )
        val days = ReadingStats.lastDays(s, today, zone)
        assertEquals(7, days.size)
        assertEquals(today.minusDays(6), days.first().date)
        assertEquals(listOf(0, 0, 0, 0, 30, 0, 150), days.map { it.words })
    }

    @Test
    fun lastDaysEmpty() {
        val days = ReadingStats.lastDays(emptyList(), LocalDate.of(2026, 12, 6), ZoneId.of("UTC"))
        assertEquals(7, days.size)
        assertTrue(days.all { it.words == 0 })
    }
}
