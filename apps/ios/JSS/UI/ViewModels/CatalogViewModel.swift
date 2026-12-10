import Foundation
import JSSCore

@MainActor
final class CatalogViewModel: ObservableObject {

    @Published var isLoading: Bool = false
    @Published var featuredBooks: [BookDto] = []
    @Published var newReleases: [BookDto] = []
    @Published var bestsellers: [BookDto] = []
    @Published var allBooks: [BookDto] = []
    @Published var searchResults: [BookDto] = []
    @Published var categories: [BookCategoryDto] = []
    @Published var wishlistBookIds: Set<String> = []
    @Published var selectedBook: BookDto? = nil

    private let repository = JssRepository.shared
    private let store = LocalStore.shared

    init() {
        wishlistBookIds = store.wishlistBookIds
        Task { await refreshCatalog() }
    }

    func refreshCatalog() async {
        isLoading = true
        async let feat = repository.fetchCatalog(featured: true)
        async let rel = repository.fetchCatalog(newRelease: true)
        async let best = repository.fetchCatalog(bestseller: true)
        async let all = repository.fetchCatalog()
        async let cats = repository.fetchCategories()

        let (f, r, b, a, c) = await (feat, rel, best, all, cats)
        featuredBooks = f
        newReleases = r
        bestsellers = b
        allBooks = a
        searchResults = a
        categories = c
        isLoading = false
    }

    func search(query: String, categorySlug: String? = nil) async {
        let cleanQuery = query.trimmingCharacters(in: .whitespacesAndNewlines)
        searchResults = await repository.fetchCatalog(
            query: cleanQuery.isEmpty ? nil : cleanQuery,
            categorySlug: categorySlug
        )
    }

    func selectBook(_ book: BookDto) {
        selectedBook = book
    }

    func toggleWishlist(bookId: String) {
        if wishlistBookIds.contains(bookId) {
            wishlistBookIds.remove(bookId)
        } else {
            wishlistBookIds.insert(bookId)
        }
        store.wishlistBookIds = wishlistBookIds
    }
}
