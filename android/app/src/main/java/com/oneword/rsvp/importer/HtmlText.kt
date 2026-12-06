package com.oneword.rsvp.importer

import org.jsoup.nodes.Element

/** Extrai o texto corrido de um trecho HTML, um bloco por parágrafo. Usado por web e EPUB. */
internal object HtmlText {

    private const val NOISE = "script, style, noscript, nav, footer, aside, form, iframe, svg, button, figure figcaption"
    private const val BLOCKS = "p, h1, h2, h3, h4, h5, h6, li, blockquote, pre"

    fun blocks(root: Element): String {
        val copy = root.clone()
        copy.select(NOISE).remove()
        // Só blocos "folha": um <li> que contém <p> é lido pelos <p>, evitando texto duplicado.
        val parts = copy.select(BLOCKS)
            .filter { el -> el.select(BLOCKS).size == 1 }
            .map { it.text().trim() }
            .filter { it.isNotEmpty() }
        return if (parts.isNotEmpty()) parts.joinToString("\n\n") else copy.wholeText().trim()
    }
}
