import Foundation
import JSSCore
import PDFKit
import UIKit

@MainActor
final class ReaderViewModel: ObservableObject {

    @Published var libraryBooks: [LibraryBookRecord] = []
    @Published var allBookmarks: [ReaderBookmark] = []
    @Published var allNotes: [ReaderNote] = []
    @Published var readerPreferences: ReaderPreferences = LocalStore.shared.readerPreferences

    @Published var isLoadingBook: Bool = false
    @Published var activeBookId: String = ""
    @Published var activeBookTitle: String = ""
    @Published var format: String = "EPUB"
    @Published var currentPage: Int = 0
    @Published var totalPages: Int = 1
    @Published var epubPages: [String] = []
    @Published var chapters: [EpubChapter] = []
    @Published var isFullScreen: Bool = false
    @Published var errorMessage: String? = nil
    @Published var searchMatches: [(pageIndex: Int, snippet: String)] = []

    private var pdfDocument: PDFDocument? = nil
    private var openStartTime: Date = Date()
    private let repository = JssRepository.shared
    private let store = LocalStore.shared

    init() {
        libraryBooks = store.loadLibrary()
        allBookmarks = store.loadBookmarks()
        allNotes = store.loadNotes()
    }

    func syncLibrary() async {
        libraryBooks = await repository.refreshLibrary()
    }

    func openBook(_ book: LibraryBookRecord) async {
        isLoadingBook = true
        errorMessage = nil
        activeBookId = book.bookId
        activeBookTitle = book.title
        currentPage = max(0, book.currentPage)
        openStartTime = Date()
        pdfDocument = nil
        epubPages = []
        chapters = []

        do {
            let (resolvedFormat, payload) = try await repository.fetchProtectedBookBytes(bookId: book.bookId)
            format = resolvedFormat.uppercased()

            if format == "PDF", let pdf = PDFDocument(data: payload) {
                pdfDocument = pdf
                totalPages = max(1, pdf.pageCount)
                currentPage = min(currentPage, totalPages - 1)
                chapters = extractPdfOutline(pdf)
            } else {
                let parsed = EpubPackageParser.parse(data: payload)
                epubPages = parsed.pages
                chapters = parsed.chapters
                totalPages = max(1, parsed.pages.count)
                currentPage = min(currentPage, totalPages - 1)
            }
        } catch {
            errorMessage = error.localizedDescription
        }
        isLoadingBook = false
    }

    func renderPdfPageImage(at index: Int, targetWidth: CGFloat) -> UIImage? {
        guard let pdf = pdfDocument,
              index >= 0,
              index < pdf.pageCount,
              let page = pdf.page(at: index) else { return nil }
        let bounds = page.bounds(for: .mediaBox)
        let scale = max(1.0, (targetWidth * 2.0) / max(1.0, bounds.width))
        let size = CGSize(width: bounds.width * scale, height: bounds.height * scale)
        return page.thumbnail(of: size, for: .mediaBox)
    }

    func setPage(_ page: Int) {
        let clamped = min(max(0, page), max(0, totalPages - 1))
        guard clamped != currentPage else { return }
        currentPage = clamped
        let elapsed = max(0, Int(Date().timeIntervalSince(openStartTime)))
        let bookId = activeBookId
        let total = totalPages
        Task {
            await repository.syncReadingProgress(
                bookId: bookId,
                page: clamped,
                totalPages: total,
                elapsedSeconds: elapsed
            )
        }
    }

    func updatePreferences(_ next: ReaderPreferences) {
        readerPreferences = next
        store.readerPreferences = next
    }

    func toggleFullScreen() {
        isFullScreen.toggle()
    }

    func bookmarksForActiveBook() -> [ReaderBookmark] {
        allBookmarks.filter { $0.bookId == activeBookId }
    }

    func notesForActiveBook() -> [ReaderNote] {
        allNotes.filter { $0.bookId == activeBookId }
    }

    func addBookmark(label: String? = nil) {
        let resolvedLabel = (label?.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty == false)
            ? label!
            : "Page \(currentPage + 1)"
        let item = ReaderBookmark(
            id: UUID().uuidString,
            bookId: activeBookId,
            pageIndex: currentPage,
            label: resolvedLabel,
            excerpt: epubPages.indices.contains(currentPage) ? String(epubPages[currentPage].prefix(90)) : nil,
            createdAtEpochMs: Int64(Date().timeIntervalSince1970 * 1000)
        )
        allBookmarks.insert(item, at: 0)
        store.saveBookmarks(allBookmarks)
    }

    func addNote(text: String, selectedText: String? = nil) {
        let clean = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !clean.isEmpty else { return }
        let item = ReaderNote(
            id: UUID().uuidString,
            bookId: activeBookId,
            pageIndex: currentPage,
            highlightColor: "GOLD",
            selectedText: selectedText,
            noteText: clean,
            createdAtEpochMs: Int64(Date().timeIntervalSince1970 * 1000)
        )
        allNotes.insert(item, at: 0)
        store.saveNotes(allNotes)
    }

    func searchInsideBook(query: String) {
        let q = query.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !q.isEmpty else {
            searchMatches = []
            return
        }
        if format == "PDF", let pdf = pdfDocument {
            let selections = pdf.findString(q, withOptions: .caseInsensitive)
            searchMatches = selections.prefix(30).compactMap { sel in
                guard let page = sel.pages.first else { return nil }
                let idx = pdf.index(for: page)
                return (idx, sel.string ?? q)
            }
        } else {
            searchMatches = epubPages.enumerated().compactMap { idx, pageText in
                guard let range = pageText.range(of: q, options: .caseInsensitive) else { return nil }
                let start = pageText.index(range.lowerBound, offsetBy: -25, limitedBy: pageText.startIndex) ?? pageText.startIndex
                let end = pageText.index(range.upperBound, offsetBy: 45, limitedBy: pageText.endIndex) ?? pageText.endIndex
                return (idx, String(pageText[start..<end]))
            }
        }
    }

    private func extractPdfOutline(_ pdf: PDFDocument) -> [EpubChapter] {
        guard let root = pdf.outlineRoot else { return [] }
        var items: [EpubChapter] = []
        for idx in 0..<root.numberOfChildren {
            guard let child = root.child(at: idx),
                  let label = child.label,
                  let destPage = child.destination?.page else { continue }
            let pageIdx = pdf.index(for: destPage)
            items.append(EpubChapter(id: "pdf-\(idx)", title: label, text: label, startPageIndex: pageIdx))
        }
        return items
    }
}
