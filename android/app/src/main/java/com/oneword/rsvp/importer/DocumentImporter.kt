package com.oneword.rsvp.importer

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.InputStream

/** Abre arquivos escolhidos pelo usuário ou compartilhados por outro app (TXT, EPUB, PDF). */
class DocumentImporter(private val context: Context) {

    enum class Kind { TXT, EPUB, PDF }

    fun import(uri: Uri, mimeType: String?): ImportedText {
        val name = displayName(uri)
        val fallbackTitle = name?.substringBeforeLast('.')?.takeIf { it.isNotBlank() } ?: "OneWord"
        val kind = kindOf(mimeType ?: context.contentResolver.getType(uri), name)
            ?: throw ImportException(ImportException.Reason.UNSUPPORTED)
        val size = fileSize(uri)
        if (size != null && size > MAX_FILE_BYTES) throw ImportException(ImportException.Reason.TOO_LARGE)

        val input = context.contentResolver.openInputStream(uri)
            ?: throw ImportException(ImportException.Reason.CORRUPT)
        return input.use {
            when (kind) {
                Kind.TXT -> ImportedText(fallbackTitle, readText(it))
                Kind.EPUB -> EpubParser.parse(it, fallbackTitle)
                Kind.PDF -> readPdf(it, fallbackTitle)
            }
        }
    }

    private fun readText(input: InputStream): String {
        val text = input.readBytes().decodeToString()
        if (text.isBlank()) throw ImportException(ImportException.Reason.NO_TEXT)
        return text
    }

    private fun readPdf(input: InputStream, fallbackTitle: String): ImportedText {
        PDFBoxResourceLoader.init(context.applicationContext)
        val doc = try {
            PDDocument.load(input)
        } catch (e: InvalidPasswordException) {
            throw ImportException(ImportException.Reason.ENCRYPTED, e)
        } catch (e: Exception) {
            throw ImportException(ImportException.Reason.CORRUPT, e)
        }
        return doc.use {
            val title = it.documentInformation?.title?.trim()?.takeIf { t -> t.isNotEmpty() } ?: fallbackTitle
            val text = PDFTextStripper().getText(it)
            if (text.isBlank()) throw ImportException(ImportException.Reason.NO_TEXT)
            ImportedText(title.take(200), text)
        }
    }

    private fun displayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment

    private fun fileSize(uri: Uri): Long? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null
        }
    }.getOrNull()

    companion object {
        private const val MAX_FILE_BYTES = 100L * 1024 * 1024
        val MIME_TYPES = arrayOf("text/plain", "application/epub+zip", "application/pdf")

        fun kindOf(mimeType: String?, fileName: String?): Kind? {
            val ext = fileName?.substringAfterLast('.', "")?.lowercase()
            return when {
                mimeType == "application/pdf" || ext == "pdf" -> Kind.PDF
                mimeType == "application/epub+zip" || ext == "epub" -> Kind.EPUB
                mimeType?.startsWith("text/plain") == true || ext == "txt" -> Kind.TXT
                else -> null
            }
        }
    }
}
