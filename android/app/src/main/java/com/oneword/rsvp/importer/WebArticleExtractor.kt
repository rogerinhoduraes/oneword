package com.oneword.rsvp.importer

import com.oneword.rsvp.core.DeepLink
import org.jsoup.Jsoup
import org.jsoup.nodes.Document

/** Artigo extraído de uma página web. */
data class ImportedText(val title: String, val text: String, val sourceUrl: String? = null)

/** Porte de `WebArticleExtractor.swift`: foca em `<article>`/`<main>` e descarta menus, scripts e rodapés. */
object WebArticleExtractor {

    private const val MAX_BYTES = 5 * 1024 * 1024
    private const val TIMEOUT_MS = 15_000

    /** Baixa e extrai. Lança [ImportException] se a URL não for web ou a página não tiver texto. */
    fun fetch(url: String, fallbackTitle: String): ImportedText {
        val safe = DeepLink.safeWebUrl(url) ?: throw ImportException(ImportException.Reason.INVALID_URL)
        val doc = try {
            Jsoup.connect(safe)
                .userAgent("Mozilla/5.0 (Linux; Android) OneWord")
                .timeout(TIMEOUT_MS)
                .maxBodySize(MAX_BYTES)
                .followRedirects(true)
                .get()
        } catch (e: Exception) {
            throw ImportException(ImportException.Reason.NETWORK, e)
        }
        return extract(doc, fallbackTitle).copy(sourceUrl = safe)
    }

    fun extract(html: String, fallbackTitle: String, baseUri: String = ""): ImportedText =
        extract(Jsoup.parse(html, baseUri), fallbackTitle)

    private fun extract(doc: Document, fallbackTitle: String): ImportedText {
        val title = doc.selectFirst("meta[property=og:title]")?.attr("content")?.trim()?.takeIf { it.isNotEmpty() }
            ?: doc.title().trim().takeIf { it.isNotEmpty() }
            ?: fallbackTitle
        val root = doc.selectFirst("article") ?: doc.selectFirst("main") ?: doc.body()
        root.select("header").filter { it.parents().none { p -> p.tagName() == "article" } }.forEach { it.remove() }
        val text = HtmlText.blocks(root)
        if (text.isBlank()) throw ImportException(ImportException.Reason.NO_TEXT)
        return ImportedText(title.take(200), text)
    }
}
