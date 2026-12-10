import JSSCore
import SwiftUI

struct HomeTabView: View {
    @ObservedObject var catalogVm: CatalogViewModel
    let libraryBooks: [LibraryBookRecord]
    let onOpenSearch: () -> Void
    let onOpenCategories: () -> Void
    let onOpenBookDetails: (BookDto) -> Void
    let onOpenReader: (LibraryBookRecord) -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                HStack(spacing: 12) {
                    Image("kqm_logo")
                        .resizable()
                        .scaledToFit()
                        .frame(width: 44, height: 44)
                        .background(Color.white)
                        .clipShape(Circle())
                    VStack(alignment: .leading, spacing: 2) {
                        Text("Knowledge of Quantum Medicine")
                            .font(KqmTypography.editorialSubhead())
                        Text("JSS Educational Reader")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    Spacer()
                }

                Button(action: onOpenSearch) {
                    HStack {
                        Image(systemName: "magnifyingglass")
                        Text("Search books, Pathology topics...")
                        Spacer()
                    }
                    .foregroundStyle(.secondary)
                    .padding(14)
                    .background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 14))
                }

                // Verified Educator Card using supplied actual photograph
                HStack(spacing: 14) {
                    Image("dr_siva_kumar")
                        .resizable()
                        .scaledToFill()
                        .frame(width: 72, height: 72)
                        .clipShape(RoundedRectangle(cornerRadius: 14))
                    VStack(alignment: .leading, spacing: 4) {
                        Text("Dr. Siva Kumar")
                            .font(KqmTypography.editorialSubhead())
                        Text("MBBS, MD (Pathology)")
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(KqmPalette.deepRed)
                        Text("Professor of Pathology • 14 Years Teaching Experience")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                }
                .padding(14)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 16))

                if let current = libraryBooks.first {
                    SectionHeaderRow(title: "Continue Reading", actionLabel: nil, action: nil)
                    Button {
                        onOpenReader(current)
                    } label: {
                        HStack {
                            VStack(alignment: .leading, spacing: 4) {
                                Text(current.title)
                                    .font(.headline)
                                    .foregroundStyle(.primary)
                                Text(current.authorName)
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                                ProgressView(value: current.percentComplete, total: 100)
                                    .tint(KqmPalette.deepRed)
                            }
                            Spacer()
                            Image(systemName: "play.circle.fill")
                                .font(.title)
                                .foregroundStyle(KqmPalette.deepRed)
                        }
                        .padding(14)
                        .background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 16))
                    }
                }

                if !catalogVm.categories.isEmpty {
                    SectionHeaderRow(title: "Categories", actionLabel: "See all", action: onOpenCategories)
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 10) {
                            ForEach(catalogVm.categories) { cat in
                                Button(cat.name) {
                                    onOpenCategories()
                                }
                                .buttonStyle(.bordered)
                                .tint(KqmPalette.royalBlue)
                            }
                        }
                    }
                }

                BookHorizontalRail(
                    title: "Featured Editions",
                    books: catalogVm.featuredBooks,
                    wishlistIds: catalogVm.wishlistBookIds,
                    onSelect: onOpenBookDetails,
                    onToggleWishlist: { catalogVm.toggleWishlist(bookId: $0) }
                )

                BookHorizontalRail(
                    title: "New Releases",
                    books: catalogVm.newReleases,
                    wishlistIds: catalogVm.wishlistBookIds,
                    onSelect: onOpenBookDetails,
                    onToggleWishlist: { catalogVm.toggleWishlist(bookId: $0) }
                )

                BookHorizontalRail(
                    title: "Popular & Recommended",
                    books: catalogVm.bestsellers.isEmpty ? catalogVm.allBooks : catalogVm.bestsellers,
                    wishlistIds: catalogVm.wishlistBookIds,
                    onSelect: onOpenBookDetails,
                    onToggleWishlist: { catalogVm.toggleWishlist(bookId: $0) }
                )
            }
            .padding(16)
        }
        .refreshable {
            await catalogVm.refreshCatalog()
        }
    }
}

struct ExploreTabView: View {
    @ObservedObject var catalogVm: CatalogViewModel
    let onOpenBookDetails: (BookDto) -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                Text("Explore Editions")
                    .font(KqmTypography.editorialHeadline())

                if catalogVm.allBooks.isEmpty {
                    EmptyCatalogNoticeView(
                        message: "No published editions are currently available in the catalog. Verified editions published by Dr. Siva Kumar will appear here."
                    )
                } else {
                    ForEach(catalogVm.allBooks) { book in
                        BookRowCard(
                            book: book,
                            isWishlisted: catalogVm.wishlistBookIds.contains(book.id),
                            onSelect: { onOpenBookDetails(book) },
                            onToggleWishlist: { catalogVm.toggleWishlist(bookId: book.id) }
                        )
                    }
                }
            }
            .padding(16)
        }
        .refreshable {
            await catalogVm.refreshCatalog()
        }
    }
}

struct SearchBooksView: View {
    @ObservedObject var catalogVm: CatalogViewModel
    let initialCategorySlug: String?
    let onOpenBookDetails: (BookDto) -> Void
    @State private var query: String = ""

    var body: some View {
        VStack(spacing: 12) {
            HStack {
                Image(systemName: "magnifyingglass")
                    .foregroundStyle(.secondary)
                TextField("Search by title, Pathology topic, ISBN", text: $query)
                    .submitLabel(.search)
                    .onSubmit {
                        Task { await catalogVm.search(query: query, categorySlug: initialCategorySlug) }
                    }
                if !query.isEmpty {
                    Button("Clear") {
                        query = ""
                        Task { await catalogVm.search(query: "", categorySlug: nil) }
                    }
                    .font(.caption)
                }
            }
            .padding(12)
            .background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 12))
            .padding(.horizontal, 16)

            List(catalogVm.searchResults) { book in
                Button {
                    onOpenBookDetails(book)
                } label: {
                    VStack(alignment: .leading, spacing: 4) {
                        Text(book.title).font(.headline).foregroundStyle(.primary)
                        Text(book.authors.map(\.name).joined(separator: ", "))
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                }
            }
            .listStyle(.plain)
        }
        .navigationTitle("Search")
    }
}

struct CategoriesListView: View {
    @ObservedObject var catalogVm: CatalogViewModel
    let onSelectCategory: (BookCategoryDto) -> Void

    var body: some View {
        List(catalogVm.categories) { cat in
            Button {
                onSelectCategory(cat)
            } label: {
                HStack {
                    VStack(alignment: .leading) {
                        Text(cat.name).font(.headline)
                        Text("\(cat.publishedBookCount) published books")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    Spacer()
                    Image(systemName: "chevron.right")
                        .foregroundStyle(.secondary)
                }
            }
        }
        .navigationTitle("Categories")
    }
}

struct BookDetailsView: View {
    let book: BookDto
    let isWishlisted: Bool
    let onToggleWishlist: () -> Void
    let onOpenInLibrary: () -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                ZStack {
                    RoundedRectangle(cornerRadius: 16)
                        .fill(KqmPalette.ivoryCard)
                        .frame(height: 220)
                    VStack(spacing: 10) {
                        Image("kqm_logo")
                            .resizable()
                            .scaledToFit()
                            .frame(width: 72, height: 72)
                        Text(book.title)
                            .font(KqmTypography.editorialSubhead())
                            .foregroundStyle(KqmPalette.deepNavy)
                            .multilineTextAlignment(.center)
                            .padding(.horizontal)
                    }
                }

                Text(book.title)
                    .font(KqmTypography.editorialHeadline())

                Text("By \(book.authors.map(\.name).joined(separator: ", ").ifEmpty("Dr. Siva Kumar"))")
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(KqmPalette.deepRed)

                HStack(spacing: 12) {
                    Text(String(format: "INR %.2f", book.effectivePriceInr))
                        .font(.title3.bold())
                    if book.discountPriceMinor != nil {
                        Text(String(format: "INR %.2f", book.originalPriceInr))
                            .font(.subheadline)
                            .strikethrough()
                            .foregroundStyle(.secondary)
                    }
                    Spacer()
                    if let format = book.format {
                        Text(format)
                            .font(.caption.bold())
                            .padding(.horizontal, 10)
                            .padding(.vertical, 4)
                            .background(KqmPalette.royalBlue.opacity(0.14), in: Capsule())
                    }
                }

                Text(book.synopsis)
                    .font(.body)

                VStack(alignment: .leading, spacing: 6) {
                    if let publisher = book.publisher { MetadataRow(label: "Publisher", value: publisher) }
                    if let isbn = book.isbn { MetadataRow(label: "ISBN", value: isbn) }
                    if let language = book.language { MetadataRow(label: "Language", value: language) }
                    if let pages = book.pageCount { MetadataRow(label: "Pages", value: "\(pages)") }
                }
                .padding()
                .background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 12))

                HStack(spacing: 12) {
                    Button(action: onOpenInLibrary) {
                        Text("Open in My Library")
                            .font(.headline)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 12)
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(KqmPalette.deepRed)

                    Button(action: onToggleWishlist) {
                        Image(systemName: isWishlisted ? "heart.fill" : "heart")
                            .padding(.vertical, 12)
                            .padding(.horizontal, 14)
                    }
                    .buttonStyle(.bordered)
                    .tint(KqmPalette.deepRed)
                }

                Text("Editions purchased via pathologyprasunna.com synchronize automatically to your JSS library after account verification.")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            .padding(16)
        }
        .navigationTitle("Book Details")
        .navigationBarTitleDisplayMode(.inline)
    }
}

private struct SectionHeaderRow: View {
    let title: String
    let actionLabel: String?
    let action: (() -> Void)?

    var body: some View {
        HStack {
            Text(title).font(KqmTypography.editorialSubhead())
            Spacer()
            if let actionLabel, let action {
                Button(actionLabel, action: action)
                    .font(.subheadline.weight(.medium))
            }
        }
    }
}

private struct BookHorizontalRail: View {
    let title: String
    let books: [BookDto]
    let wishlistIds: Set<String>
    let onSelect: (BookDto) -> Void
    let onToggleWishlist: (String) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(title).font(KqmTypography.editorialSubhead())
            if books.isEmpty {
                EmptyCatalogNoticeView(message: "Verified \(title.lowercased()) will appear once published.")
            } else {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 12) {
                        ForEach(books) { book in
                            BookRowCard(
                                book: book,
                                isWishlisted: wishlistIds.contains(book.id),
                                onSelect: { onSelect(book) },
                                onToggleWishlist: { onToggleWishlist(book.id) }
                            )
                            .frame(width: 245)
                        }
                    }
                }
            }
        }
    }
}

struct BookRowCard: View {
    let book: BookDto
    let isWishlisted: Bool
    let onSelect: () -> Void
    let onToggleWishlist: () -> Void

    var body: some View {
        Button(action: onSelect) {
            VStack(alignment: .leading, spacing: 8) {
                HStack {
                    Text(book.format ?? "EPUB")
                        .font(.caption2.bold())
                        .padding(.horizontal, 8)
                        .padding(.vertical, 3)
                        .background(KqmPalette.richGold.opacity(0.2), in: Capsule())
                    Spacer()
                    Button(action: onToggleWishlist) {
                        Image(systemName: isWishlisted ? "heart.fill" : "heart")
                            .foregroundStyle(KqmPalette.deepRed)
                    }
                    .buttonStyle(.plain)
                }

                Text(book.title)
                    .font(.headline)
                    .foregroundStyle(.primary)
                    .lineLimit(2)

                Text(book.authors.map(\.name).joined(separator: ", ").ifEmpty("Dr. Siva Kumar"))
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .lineLimit(1)

                Text(String(format: "INR %.2f", book.effectivePriceInr))
                    .font(.subheadline.bold())
                    .foregroundStyle(KqmPalette.deepRed)
            }
            .padding(14)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 16))
        }
        .buttonStyle(.plain)
    }
}

private struct MetadataRow: View {
    let label: String
    let value: String
    var body: some View {
        HStack {
            Text(label).font(.caption).foregroundStyle(.secondary)
            Spacer()
            Text(value).font(.caption.weight(.medium))
        }
    }
}

struct EmptyCatalogNoticeView: View {
    let message: String
    var body: some View {
        Text(message)
            .font(.subheadline)
            .foregroundStyle(.secondary)
            .padding(14)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 12))
    }
}

private extension String {
    func ifEmpty(_ fallback: String) -> String {
        isEmpty ? fallback : self
    }
}
