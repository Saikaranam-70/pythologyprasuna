package com.kqm.jss

import com.kqm.jss.data.local.*
import com.kqm.jss.domain.repository.JssRepository
import com.kqm.jss.ui.viewmodel.ReaderViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReaderViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repo: JssRepository
    private lateinit var prefs: PreferencesDataStore

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
        repo = mockk(relaxed = true)
        prefs = mockk(relaxed = true)
        every { repo.observeLibrary } returns flowOf(emptyList())
        every { repo.observeAllBookmarks } returns flowOf(emptyList())
        every { prefs.readerSettings } returns flowOf(ReaderSettings())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `opening protected EPUB book paginates text and updates page progress`() = runTest {
        val book = LibraryBookEntity(
            bookId = "b1", slug = "pathology-essentials", title = "Pathology Essentials",
            authorName = "Dr. Siva Kumar", format = "EPUB", coverUrl = null,
            synopsis = "Educational text", percentComplete = 0.0, currentPage = 0, totalPages = 2, lastReadEpochMs = 0L
        )
        val longContent = "<p>${"Pathology educational text. ".repeat(80)}</p>"
        coEvery { repo.fetchProtectedBookBytes("b1") } returns Result.success("EPUB" to longContent.toByteArray())

        val vm = ReaderViewModel(repo, prefs)
        vm.openBook(book)
        advanceUntilIdle()

        assertFalse(vm.readerState.value.isLoading)
        assertTrue(vm.readerState.value.epubPages.size >= 2)

        vm.setPage(1, vm.readerState.value.epubPages.size)
        advanceUntilIdle()

        coVerify { repo.saveProgress("b1", 2, vm.readerState.value.epubPages.size, 5L) }
    }
}
