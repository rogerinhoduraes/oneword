package com.oneword.rsvp.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/** Documento da biblioteca. O texto fica só no aparelho. */
@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val sourceUrl: String?,
    /** Texto já limpo pelo TextParser; as palavras são recalculadas ao abrir. */
    val text: String,
    val wordCount: Int,
    val currentIndex: Int = 0,
    val createdAt: Long,
    val lastOpenedAt: Long? = null,
)

/** Resumo para a lista, sem carregar o texto inteiro de cada livro. */
data class DocumentSummary(
    val id: Long,
    val title: String,
    val wordCount: Int,
    val currentIndex: Int,
    val createdAt: Long,
    val lastOpenedAt: Long?,
    /** Começo do texto, para a prévia na lista. */
    val snippet: String,
)

@Entity(tableName = "sessions", indices = [Index("documentId")])
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val documentId: Long,
    val startedAt: Long,
    val durationSeconds: Double,
    val wordsRead: Int,
    val averageWpm: Int,
)

@Dao
interface DocumentDao {
    @Query(
        "SELECT id, title, wordCount, currentIndex, createdAt, lastOpenedAt, substr(text, 1, 160) AS snippet FROM documents " +
            "ORDER BY COALESCE(lastOpenedAt, createdAt) DESC"
    )
    fun observeSummaries(): Flow<List<DocumentSummary>>

    @Query("SELECT * FROM documents WHERE id = :id")
    suspend fun get(id: Long): DocumentEntity?

    @Insert
    suspend fun insert(doc: DocumentEntity): Long

    @Query("UPDATE documents SET currentIndex = :index, lastOpenedAt = :openedAt WHERE id = :id")
    suspend fun updateProgress(id: Long, index: Int, openedAt: Long)

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM sessions ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<SessionEntity>>

    @Insert
    suspend fun insert(session: SessionEntity)
}

@Database(entities = [DocumentEntity::class, SessionEntity::class], version = 1, exportSchema = false)
abstract class OneWordDatabase : RoomDatabase() {
    abstract fun documents(): DocumentDao
    abstract fun sessions(): SessionDao

    companion object {
        fun create(context: Context): OneWordDatabase =
            Room.databaseBuilder(context, OneWordDatabase::class.java, "oneword.db").build()
    }
}
