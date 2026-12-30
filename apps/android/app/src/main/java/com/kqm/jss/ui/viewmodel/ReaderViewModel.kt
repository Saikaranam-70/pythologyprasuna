package com.kqm.jss.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kqm.jss.data.local.*
import com.kqm.jss.domain.repository.JssRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

data class ReaderSessionState(
    val bookId: String = "",
    val title: String = "",
    val format: String = "EPUB",
    val isLoading: Boolean = false,
    val contentBytes: ByteArray? = null,
    val epubPages: List<String> = emptyList(),
    val currentPage: Int = 0,
    val totalPages: Int = 1,
    val isFullScreen: Boolean = false,
    val searchQuery: String = "",
    val errorMessage: String? = null
)

@HiltViewModel
class ReaderViewModel @Inject constructor(
    private val repository: JssRepository,
    private val prefs: PreferencesDataStore
) : ViewModel() {

    val libraryBooks: StateFlow<List<LibraryBookEntity>> = repository.observeLibrary
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBookmarks: StateFlow<List<BookmarkEntity>> = repository.observeAllBookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val readerSettings: StateFlow<ReaderSettings> = prefs.readerSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReaderSettings())

    private val _readerState = MutableStateFlow(ReaderSessionState())
    val readerState: StateFlow<ReaderSessionState> = _readerState.asStateFlow()

    fun resetSession() {
        openJob?.cancel()
        _readerState.value = ReaderSessionState()
    }

    fun syncLibrary() {
        viewModelScope.launch { repository.refreshLibrary() }
    }

    private var openJob: kotlinx.coroutines.Job? = null

    fun openBook(book: LibraryBookEntity) {
        openJob?.cancel()
        openJob = viewModelScope.launch {
            _readerState.value = ReaderSessionState(
                bookId = book.bookId,
                title = book.title,
                format = book.format,
                isLoading = true,
                currentPage = (book.currentPage - 1).coerceAtLeast(0),
                totalPages = book.totalPages.coerceAtLeast(1)
            )
            repository.fetchProtectedBookBytes(book.bookId)
                .onSuccess { (format, bytes) ->
                    if (!isActive) return@launch
                    val pages = if (format.equals("EPUB", ignoreCase = true)) {
                        paginateEpubText(bytes)
                    } else {
                        emptyList()
                    }
                    _readerState.update {
                        it.copy(
                            isLoading = false,
                            format = format,
                            contentBytes = bytes,
                            epubPages = pages,
                            totalPages = if (pages.isNotEmpty()) pages.size else it.totalPages
                        )
                    }
                }
                .onFailure { err ->
                    if (err is kotlinx.coroutines.CancellationException) return@launch
                    _readerState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Unable to unlock book on this device."
                        )
                    }
                }
        }
    }

    private val progressLock = kotlinx.coroutines.sync.Mutex()

    fun setPage(page: Int, totalPages: Int) {
        val clamped = page.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
        _readerState.update { it.copy(currentPage = clamped, totalPages = totalPages.coerceAtLeast(1)) }
        val bookId = _readerState.value.bookId
        if (bookId.isNotBlank()) {
            viewModelScope.launch {
                progressLock.withLock {
                    if (_readerState.value.bookId == bookId && _readerState.value.currentPage == clamped) {
                        repository.saveProgress(bookId, clamped + 1, totalPages.coerceAtLeast(1), 5L)
                    }
                }
            }
        }
    }

    fun toggleFullScreen() {
        _readerState.update { it.copy(isFullScreen = !it.isFullScreen) }
    }

    fun updateSettings(next: ReaderSettings) {
        viewModelScope.launch { prefs.updateReaderSettings(next) }
    }

    fun bookmarkCurrentPage(label: String) {
        val s = _readerState.value
        if (s.bookId.isBlank()) return
        viewModelScope.launch {
            repository.addBookmark(s.bookId, s.currentPage + 1, label.ifBlank { "Page ${s.currentPage + 1}" })
        }
    }

    fun saveNoteOnCurrentPage(noteText: String) {
        val s = _readerState.value
        if (s.bookId.isBlank() || noteText.isBlank()) return
        viewModelScope.launch {
            repository.addNote(s.bookId, s.currentPage + 1, noteText.trim())
        }
    }

    fun observeBookmarksForCurrentBook(bookId: String): Flow<List<BookmarkEntity>> =
        repository.observeBookBookmarks(bookId)

    fun observeNotesForCurrentBook(bookId: String): Flow<List<NoteEntity>> =
        repository.observeBookNotes(bookId)

    private fun paginateEpubText(bytes: ByteArray): List<String> {
        val raw = String(bytes, Charsets.UTF_8)
            .replace(Regex("<[^>]+>"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (raw.isBlank()) return listOf("Empty digital chapter")
        val chunkSize = 1200
        return raw.chunked(chunkSize)
    }
}
