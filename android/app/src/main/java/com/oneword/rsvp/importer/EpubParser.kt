package com.oneword.rsvp.importer

import org.jsoup.Jsoup
import org.jsoup.parser.Parser
import java.io.InputStream
import java.net.URLDecoder
import java.util.zip.ZipInputStream

/** Lê um EPUB (zip com OPF + capítulos XHTML) na ordem do spine. */
object EpubParser {

    private const val MAX_TOTAL_BYTES = 80L * 1024 * 1024 // proteção contra "zip bomb"
    private const val MAX_ENTRIES = 5_000

    fun parse(input: InputStream, fallbackTitle: String): ImportedText {
        val files = readZip(input)
        val container = files["META-INF/container.xml"] ?: throw ImportException(ImportException.Reason.CORRUPT)
        val opfPath = Jsoup.parse(container.decodeToString(), "", Parser.xmlParser())
            .selectFirst("rootfile")?.attr("full-path")?.takeIf { it.isNotBlank() }
            ?: throw ImportException(ImportException.Reason.CORRUPT)
        val opfBytes = files[opfPath] ?: throw ImportException(ImportException.Reason.CORRUPT)
        val opf = Jsoup.parse(opfBytes.decodeToString(), "", Parser.xmlParser())
        val baseDir = opfPath.substringBeforeLast('/', "").let { if (it.isEmpty()) "" else "$it/" }

        val title = opf.selectFirst("dc|title, title")?.text()?.trim()?.takeIf { it.isNotEmpty() } ?: fallbackTitle
        val manifest = opf.select("manifest > item").associate { it.attr("id") to it.attr("href") }
        val chapters = opf.select("spine > itemref").mapNotNull { ref ->
            val href = manifest[ref.attr("idref")] ?: return@mapNotNull null
            val path = normalize(baseDir + decode(href.substringBefore('#')))
            val bytes = files[path] ?: return@mapNotNull null
            HtmlText.blocks(Jsoup.parse(bytes.decodeToString()).body()).takeIf { it.isNotBlank() }
        }
        val text = chapters.joinToString("\n\n")
        if (text.isBlank()) throw ImportException(ImportException.Reason.NO_TEXT)
        return ImportedText(title.take(200), text)
    }

    private fun readZip(input: InputStream): Map<String, ByteArray> {
        val files = HashMap<String, ByteArray>()
        var total = 0L
        try {
            ZipInputStream(input).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entry.isDirectory) continue
                    if (files.size >= MAX_ENTRIES) throw ImportException(ImportException.Reason.TOO_LARGE)
                    // Lê em blocos e para assim que passa do limite, sem descompactar a entrada inteira antes.
                    val out = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val n = zip.read(buffer)
                        if (n < 0) break
                        total += n
                        if (total > MAX_TOTAL_BYTES) throw ImportException(ImportException.Reason.TOO_LARGE)
                        out.write(buffer, 0, n)
                    }
                    files[entry.name.trimStart('/')] = out.toByteArray()
                }
            }
        } catch (e: ImportException) {
            throw e
        } catch (e: Exception) {
            throw ImportException(ImportException.Reason.CORRUPT, e)
        }
        return files
    }

    /** Resolve "./" e "../" dentro do zip. */
    private fun normalize(path: String): String {
        val out = ArrayDeque<String>()
        for (part in path.split('/')) {
            when (part) {
                "", "." -> Unit
                ".." -> out.removeLastOrNull()
                else -> out.addLast(part)
            }
        }
        return out.joinToString("/")
    }

    private fun decode(s: String) = runCatching { URLDecoder.decode(s.replace("+", "%2B"), "UTF-8") }.getOrDefault(s)
}
