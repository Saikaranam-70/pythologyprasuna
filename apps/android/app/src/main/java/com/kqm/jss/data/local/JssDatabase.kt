package com.kqm.jss.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "library_books")
data class LibraryBookEntity(
    @PrimaryKey val bookId: String,
    val slug: String,
    val title: String,
    val authorName: String,
    val format: String,
    val coverUrl: String?,
    val synopsis: String,
    val percentComplete: Double,
    val currentPage: Int,
    val totalPages: Int,
    val lastReadEpochMs: Long
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val location: String,
    val label: String,
    val excerpt: String?,
    val createdAtMs: Long
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val location: String,
    val selectedText: String?,
    val highlightColor: String,
    val noteText: String,
    val createdAtMs: Long
)

@Dao
interface LibraryDao {
    @Query("SELECT * FROM library_books ORDER BY lastReadEpochMs DESC")
    fun observeLibrary(): Flow<List<LibraryBookEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBooks(books: List<LibraryBookEntity>)

    @Query("UPDATE library_books SET currentPage = :page, totalPages = :total, percentComplete = :pct, lastReadEpochMs = :ts WHERE bookId = :bookId")
    suspend fun updateProgress(bookId: String, page: Int, total: Int, pct: Double, ts: Long)

    @Query("SELECT * FROM bookmarks WHERE bookId = :bookId ORDER BY createdAtMs DESC")
    fun observeBookmarks(bookId: String): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks ORDER BY createdAtMs DESC")
    fun observeAllBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: String)

    @Query("SELECT * FROM notes WHERE bookId = :bookId ORDER BY createdAtMs DESC")
    fun observeNotes(bookId: String): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity)

    @Query("DELETE FROM bookmarks")
    suspend fun clearBookmarks()

    @Query("DELETE FROM notes")
    suspend fun clearNotes()

    @Transaction
    suspend fun clearSession() {
        clearBookmarks()
        clearNotes()
        clearAllBooks()
    }

    @Transaction
    suspend fun replaceLibrary(books: List<LibraryBookEntity>) {
        clearAllBooks()
        upsertBooks(books)
    }

    @Query("DELETE FROM library_books")
    suspend fun clearAllBooks()
}

@Database(
    entities = [LibraryBookEntity::class, BookmarkEntity::class, NoteEntity::class],
    version = 1,
    exportSchema = false
)
abstract class JssDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao
}
