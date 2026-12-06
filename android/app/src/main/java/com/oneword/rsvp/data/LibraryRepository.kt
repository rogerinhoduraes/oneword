package com.oneword.rsvp.data

import com.oneword.rsvp.core.TextParser
import com.oneword.rsvp.importer.ImportException
import com.oneword.rsvp.importer.ImportedText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LibraryRepository(private val db: OneWordDatabase) {

    val documents = db.documents().observeSummaries()
    val sessions = db.sessions().observeAll()

    /** Limpa o texto, conta as palavras e guarda. Devolve o id do documento novo. */
    suspend fun add(imported: ImportedText): Long = withContext(Dispatchers.Default) {
        val parsed = TextParser.parse(imported.text)
        if (parsed.words.isEmpty()) throw ImportException(ImportException.Reason.NO_TEXT)
        db.documents().insert(
            DocumentEntity(
                title = imported.title.ifBlank { parsed.words.take(6).joinToString(" ") },
                sourceUrl = imported.sourceUrl,
                text = parsed.cleanedText,
                wordCount = parsed.words.size,
                createdAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun get(id: Long) = db.documents().get(id)

    suspend fun saveProgress(id: Long, index: Int) =
        db.documents().updateProgress(id, index, System.currentTimeMillis())

    suspend fun delete(id: Long) = db.documents().delete(id)

    suspend fun recordSession(documentId: Long, startedAt: Long, seconds: Double, words: Int) {
        if (words <= 0 || seconds < 1.0) return
        db.sessions().insert(
            SessionEntity(
                documentId = documentId,
                startedAt = startedAt,
                durationSeconds = seconds,
                wordsRead = words,
                averageWpm = (words / (seconds / 60.0)).toInt(),
            )
        )
    }
}
