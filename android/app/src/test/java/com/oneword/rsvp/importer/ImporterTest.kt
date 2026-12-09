package com.oneword.rsvp.importer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ImporterTest {

    @Test fun webArticleKeepsOnlyTheArticle() {
        val html = """
            <html><head><title>Fallback</title><meta property="og:title" content="Artigo de teste"></head>
            <body><header><nav>Menu Início Contato</nav></header>
            <article><h1>Título</h1><p>Primeiro parágrafo.</p><div><p>Segundo parágrafo.</p></div>
            <script>alert(1)</script><aside>Leia também</aside></article>
            <footer>Rodapé</footer></body></html>
        """.trimIndent()
        val result = WebArticleExtractor.extract(html, "x")
        assertEquals("Artigo de teste", result.title)
        assertEquals("Título\n\nPrimeiro parágrafo.\n\nSegundo parágrafo.", result.text)
        assertFalse(result.text.contains("Menu"))
        assertFalse(result.text.contains("alert"))
    }

    @Test fun webPageWithoutTextFails() {
        expectReason(ImportException.Reason.NO_TEXT) { WebArticleExtractor.extract("<html><body><script>x()</script></body></html>", "x") }
    }

    @Test fun epubReadsChaptersInSpineOrder() {
        val epub = zip(
            "mimetype" to "application/epub+zip",
            "META-INF/container.xml" to """<?xml version="1.0"?><container><rootfiles><rootfile full-path="OEBPS/content.opf"/></rootfiles></container>""",
            "OEBPS/content.opf" to """<?xml version="1.0"?><package xmlns:dc="http://purl.org/dc/elements/1.1/">
                <metadata><dc:title>Dom Casmurro</dc:title></metadata>
                <manifest><item id="c1" href="text/cap%201.xhtml"/><item id="c2" href="text/cap2.xhtml"/></manifest>
                <spine><itemref idref="c2"/><itemref idref="c1"/></spine></package>""",
            "OEBPS/text/cap 1.xhtml" to "<html><body><p>Capítulo um.</p></body></html>",
            "OEBPS/text/cap2.xhtml" to "<html><body><p>Capítulo dois.</p></body></html>",
        )
        val result = EpubParser.parse(ByteArrayInputStream(epub), "fallback")
        assertEquals("Dom Casmurro", result.title)
        assertEquals("Capítulo dois.\n\nCapítulo um.", result.text)
    }

    @Test fun epubWithoutContainerIsCorrupt() {
        expectReason(ImportException.Reason.CORRUPT) { EpubParser.parse(ByteArrayInputStream(zip("a.txt" to "x")), "f") }
    }

    @Test fun zipBombIsRejected() {
        // ~100 MB de zeros comprimidos em poucos KB: precisa parar no limite de 80 MB.
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            z.putNextEntry(ZipEntry("bomba.xhtml"))
            val zeros = ByteArray(1024 * 1024)
            repeat(100) { z.write(zeros) }
            z.closeEntry()
        }
        expectReason(ImportException.Reason.TOO_LARGE) { EpubParser.parse(ByteArrayInputStream(out.toByteArray()), "f") }
    }

    @Test fun notAZipIsCorrupt() {
        expectReason(ImportException.Reason.CORRUPT) { EpubParser.parse(ByteArrayInputStream("texto".toByteArray()), "f") }
    }

    @Test fun kindOfFile() {
        assertEquals(DocumentImporter.Kind.PDF, DocumentImporter.kindOf("application/pdf", null))
        assertEquals(DocumentImporter.Kind.EPUB, DocumentImporter.kindOf("application/octet-stream", "Livro.EPUB"))
        assertEquals(DocumentImporter.Kind.TXT, DocumentImporter.kindOf("text/plain", "notas"))
        assertEquals(null, DocumentImporter.kindOf("image/png", "foto.png"))
    }

    private fun expectReason(reason: ImportException.Reason, block: () -> Unit) {
        try {
            block()
            fail("esperava $reason")
        } catch (e: ImportException) {
            assertEquals(reason, e.reason)
        }
    }

    private fun zip(vararg entries: Pair<String, String>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            for ((name, body) in entries) {
                z.putNextEntry(ZipEntry(name))
                z.write(body.toByteArray())
                z.closeEntry()
            }
        }
        assertTrue(out.size() > 0)
        return out.toByteArray()
    }

    private val html = "<html><body><article><p>Texto do artigo.</p></article></body></html>"
    private fun hop(location: String?) = WebArticleExtractor.Hop(location) { org.jsoup.Jsoup.parse(html) }
    private val publicDns = { _: String -> listOf(java.net.InetAddress.getByAddress(byteArrayOf(93.toByte(), 184.toByte(), 216.toByte(), 34))) }

    @Test fun redirectParaIpPrivadoERecusado() {
        expectReason(ImportException.Reason.INVALID_URL) {
            WebArticleExtractor.fetch("https://exemplo.com/a", "x", { u -> hop(if (u.contains("exemplo")) "http://192.168.0.1/x" else null) }, publicDns)
        }
    }

    @Test fun redirectParaNomeQueResolveParaIpPrivadoERecusado() {
        val dns = { h: String -> listOf(java.net.InetAddress.getByAddress(if (h == "interno.exemplo.com") byteArrayOf(10, 0, 0, 1) else byteArrayOf(93.toByte(), 184.toByte(), 216.toByte(), 34))) }
        expectReason(ImportException.Reason.INVALID_URL) {
            WebArticleExtractor.fetch("https://exemplo.com/a", "x", { u -> hop(if (u.contains("//exemplo")) "https://interno.exemplo.com/" else null) }, dns)
        }
    }

    @Test fun redirectPublicoERelativoSaoAceitos() {
        val visited = mutableListOf<String>()
        val r = WebArticleExtractor.fetch("https://exemplo.com/a", "x", { u ->
            visited += u
            hop(when (u) { "https://exemplo.com/a" -> "/b"; "https://exemplo.com/b" -> "http://outro.com/c"; else -> null })
        }, publicDns)
        assertEquals(listOf("https://exemplo.com/a", "https://exemplo.com/b", "https://outro.com/c"), visited)
        assertEquals("https://outro.com/c", r.sourceUrl)
    }

    @Test fun maisDeCincoRedirectsERecusado() {
        expectReason(ImportException.Reason.INVALID_URL) {
            WebArticleExtractor.fetch("https://exemplo.com/0", "x", { hop("https://exemplo.com/next") }, publicDns)
        }
        var n = 0 // exatamente 5 saltos ainda passa
        WebArticleExtractor.fetch("https://exemplo.com/0", "x", { hop(if (n++ < 5) "https://exemplo.com/n" else null) }, publicDns)
    }
}
