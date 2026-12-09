package com.oneword.rsvp.importer

import com.oneword.rsvp.core.DeepLink
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.net.InetAddress
import java.net.URI

/** Artigo extraído de uma página web. */
data class ImportedText(val title: String, val text: String, val sourceUrl: String? = null)

/** Porte de `WebArticleExtractor.swift`: foca em `<article>`/`<main>` e descarta menus, scripts e rodapés. */
object WebArticleExtractor {

    private const val MAX_BYTES = 5 * 1024 * 1024
    private const val TIMEOUT_MS = 15_000

    private const val MAX_REDIRECTS = 5

    /** Uma resposta HTTP: [location] preenchido quando é um redirecionamento. */
    internal class Hop(val location: String?, val document: () -> Document)

    /** Baixa e extrai. Lança [ImportException] se a URL não for web ou a página não tiver texto. */
    fun fetch(url: String, fallbackTitle: String): ImportedText = fetch(url, fallbackTitle, ::open, ::resolveHost)

    internal fun fetch(
        url: String,
        fallbackTitle: String,
        open: (String) -> Hop,
        resolveHost: (String) -> List<InetAddress>,
    ): ImportedText {
        var current = DeepLink.safeWebUrl(url) ?: throw ImportException(ImportException.Reason.INVALID_URL)
        val doc = try {
            var hops = 0
            var found: Document? = null
            while (found == null) {
                if (!resolvesPublic(current, resolveHost)) throw ImportException(ImportException.Reason.INVALID_URL)
                val hop = open(current)
                val location = hop.location
                if (location == null) {
                    found = hop.document()
                } else {
                    if (++hops > MAX_REDIRECTS) throw ImportException(ImportException.Reason.INVALID_URL)
                    // Cada salto passa pelo mesmo filtro do link inicial (esquema web, host público, http vira https).
                    current = DeepLink.safeWebUrl(URI(current).resolve(location).toString())
                        ?: throw ImportException(ImportException.Reason.INVALID_URL)
                }
            }
            found
        } catch (e: ImportException) {
            throw e
        } catch (e: Exception) {
            throw ImportException(ImportException.Reason.NETWORK, e)
        }
        return extract(doc, fallbackTitle).copy(sourceUrl = current)
    }

    private fun open(url: String): Hop {
        val res = Jsoup.connect(url)
            .userAgent("Mozilla/5.0 (Linux; Android) OneWord")
            .timeout(TIMEOUT_MS)
            .maxBodySize(MAX_BYTES)
            .followRedirects(false)
            .execute()
        return Hop(if (res.statusCode() in 300..399) res.header("Location") else null) { res.parse() }
    }

    private fun resolveHost(host: String): List<InetAddress> = InetAddress.getAllByName(host).toList()

    /** Melhor esforço: recusa se o nome resolver para IP local/privado (a conexão resolve de novo, então não é garantia). */
    private fun resolvesPublic(url: String, resolveHost: (String) -> List<InetAddress>): Boolean {
        val host = URI(url).host.trim('[', ']')
        return resolveHost(host).all {
            val a = it.hostAddress.substringBefore('%')
            DeepLink.safeWebUrl("https://" + if (':' in a) "[$a]" else a) != null
        }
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
