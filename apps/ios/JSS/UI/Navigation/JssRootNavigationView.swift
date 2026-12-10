import JSSCore
import SwiftUI

enum MainTab: Hashable {
    case home, explore, library, wishlist, profile
}

enum AppFlowRoute: Hashable {
    case splash
    case onboarding
    case login
    case otp
    case deviceVerification
    case main
}

enum PushDestination: Hashable {
    case search(categorySlug: String?)
    case categories
    case bookDetails(BookDto)
    case profileSub(ProfileTabView.ProfileDestination)
}

struct JssRootNavigationView: View {
    @Binding var themeMode: AppThemeMode
    let onPersistTheme: (AppThemeMode) -> Void

    @EnvironmentObject private var authVm: AuthViewModel
    @EnvironmentObject private var catalogVm: CatalogViewModel
    @EnvironmentObject private var readerVm: ReaderViewModel

    @State private var flowRoute: AppFlowRoute = .splash
    @State private var selectedTab: MainTab = .home
    @State private var navPath = NavigationPath()
    @State private var isReaderPresented: Bool = false

    var body: some View {
        Group {
            switch flowRoute {
            case .splash:
                SplashView {
                    if authVm.isAuthenticated {
                        flowRoute = .main
                        Task { await readerVm.syncLibrary() }
                    } else if LocalStore.shared.isOnboarded {
                        flowRoute = .login
                    } else {
                        flowRoute = .onboarding
                    }
                }
            case .onboarding:
                OnboardingView {
                    LocalStore.shared.isOnboarded = true
                    flowRoute = .login
                }
            case .login:
                EmailLoginView(authVm: authVm)
            case .otp:
                OtpVerificationView(authVm: authVm)
            case .deviceVerification:
                DeviceVerificationView(authVm: authVm) {
                    flowRoute = .login
                }
            case .main:
                NavigationStack(path: $navPath) {
                    TabView(selection: $selectedTab) {
                        HomeTabView(
                            catalogVm: catalogVm,
                            libraryBooks: readerVm.libraryBooks,
                            onOpenSearch: { navPath.append(PushDestination.search(categorySlug: nil)) },
                            onOpenCategories: { navPath.append(PushDestination.categories) },
                            onOpenBookDetails: { navPath.append(PushDestination.bookDetails($0)) },
                            onOpenReader: { openBookInReader($0) }
                        )
                        .tabItem { Label("Home", systemImage: "house.fill") }
                        .tag(MainTab.home)

                        ExploreTabView(
                            catalogVm: catalogVm,
                            onOpenBookDetails: { navPath.append(PushDestination.bookDetails($0)) }
                        )
                        .tabItem { Label("Explore", systemImage: "safari.fill") }
                        .tag(MainTab.explore)

                        MyLibraryTabView(
                            readerVm: readerVm,
                            onOpenReader: { openBookInReader($0) }
                        )
                        .tabItem { Label("Library", systemImage: "books.vertical.fill") }
                        .tag(MainTab.library)

                        WishlistTabView(
                            catalogVm: catalogVm,
                            onOpenBookDetails: { navPath.append(PushDestination.bookDetails($0)) }
                        )
                        .tabItem { Label("Wishlist", systemImage: "heart.fill") }
                        .tag(MainTab.wishlist)

                        ProfileTabView(authVm: authVm) { sub in
                            navPath.append(PushDestination.profileSub(sub))
                        }
                        .tabItem { Label("Profile", systemImage: "person.fill") }
                        .tag(MainTab.profile)
                    }
                    .tint(KqmPalette.deepRed)
                    .navigationDestination(for: PushDestination.self) { dest in
                        switch dest {
                        case .search(let catSlug):
                            SearchBooksView(catalogVm: catalogVm, initialCategorySlug: catSlug) { book in
                                navPath.append(PushDestination.bookDetails(book))
                            }
                        case .categories:
                            CategoriesListView(catalogVm: catalogVm) { category in
                                Task { await catalogVm.search(query: "", categorySlug: category.slug) }
                                navPath.append(PushDestination.search(categorySlug: category.slug))
                            }
                        case .bookDetails(let book):
                            BookDetailsView(
                                book: book,
                                isWishlisted: catalogVm.wishlistBookIds.contains(book.id),
                                onToggleWishlist: { catalogVm.toggleWishlist(bookId: book.id) },
                                onOpenInLibrary: {
                                    navPath = NavigationPath()
                                    selectedTab = .library
                                }
                            )
                        case .profileSub(let sub):
                            switch sub {
                            case .devices:
                                DeviceManagementView(authVm: authVm)
                            case .bookmarks:
                                BookmarksListView(bookmarks: readerVm.allBookmarks)
                            case .history:
                                ReadingHistoryView(libraryBooks: readerVm.libraryBooks) { book in
                                    openBookInReader(book)
                                }
                            case .notifications:
                                NotificationsView()
                            case .support:
                                SupportView()
                            case .settings:
                                SettingsView(
                                    themeMode: $themeMode,
                                    readerVm: readerVm,
                                    onPersistTheme: onPersistTheme,
                                    onLogout: {
                                        authVm.logout()
                                        navPath = NavigationPath()
                                        flowRoute = .login
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
        .onChange(of: authVm.otpSent) { _, sent in
            if sent && flowRoute == .login { flowRoute = .otp }
        }
        .onChange(of: authVm.deviceConflict) { _, conflict in
            if conflict { flowRoute = .deviceVerification }
        }
        .onChange(of: authVm.isAuthenticated) { _, authed in
            if authed {
                flowRoute = .main
                Task { await readerVm.syncLibrary() }
            }
        }
        .fullScreenCover(isPresented: $isReaderPresented) {
            NativeBookReaderView(readerVm: readerVm) {
                isReaderPresented = false
            }
        }
    }

    private func openBookInReader(_ book: LibraryBookRecord) {
        isReaderPresented = true
        Task { await readerVm.openBook(book) }
    }
}
