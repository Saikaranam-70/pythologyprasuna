import JSSCore
import SwiftUI
import UserNotifications

struct MyLibraryTabView: View {
    @ObservedObject var readerVm: ReaderViewModel
    let onOpenReader: (LibraryBookRecord) -> Void
    @State private var search: String = ""
    @State private var selectedFilter: LibraryFilter = .all

    enum LibraryFilter: String, CaseIterable {
        case all = "All"
        case recent = "Recently Read"
        case completed = "Completed"
    }

    private var filteredBooks: [LibraryBookRecord] {
        var list = readerVm.libraryBooks
        if selectedFilter == .completed {
            list = list.filter { $0.percentComplete >= 99.0 }
        } else if selectedFilter == .recent {
            list = list.sorted { $0.lastReadEpochMs > $1.lastReadEpochMs }
        }
        let q = search.trimmingCharacters(in: .whitespacesAndNewlines)
        if !q.isEmpty {
            list = list.filter { $0.title.localizedCaseInsensitiveContains(q) }
        }
        return list
    }

    var body: some View {
        VStack(spacing: 12) {
            HStack {
                Text("My Library")
                    .font(KqmTypography.editorialHeadline())
                Spacer()
                Button("Sync") {
                    Task { await readerVm.syncLibrary() }
                }
            }
            .padding(.horizontal, 16)

            Picker("Filter", selection: $selectedFilter) {
                ForEach(LibraryFilter.allCases, id: \.self) { f in
                    Text(f.rawValue).tag(f)
                }
            }
            .pickerStyle(.segmented)
            .padding(.horizontal, 16)

            TextField("Filter library...", text: $search)
                .padding(10)
                .background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 10))
                .padding(.horizontal, 16)

            if filteredBooks.isEmpty {
                Spacer()
                EmptyCatalogNoticeView(
                    message: "No purchased books yet in your JSS library. Books purchased with your pathologyprasunna.com account sync here automatically."
                )
                .padding(.horizontal, 16)
                Spacer()
            } else {
                List(filteredBooks) { book in
                    HStack(spacing: 12) {
                        VStack(alignment: .leading, spacing: 4) {
                            Text(book.title).font(.headline)
                            Text("\(book.authorName) • \(book.format)")
                                .font(.caption)
                                .foregroundStyle(.secondary)
                            ProgressView(value: book.percentComplete, total: 100)
                                .tint(KqmPalette.deepRed)
                            Text("Page \(book.currentPage + 1) of \(book.totalPages) • \(Int(book.percentComplete))%")
                                .font(.caption2)
                                .foregroundStyle(.secondary)
                        }
                        Spacer()
                        Button("Read") {
                            onOpenReader(book)
                        }
                        .buttonStyle(.borderedProminent)
                        .tint(KqmPalette.deepRed)
                    }
                    .padding(.vertical, 6)
                }
                .listStyle(.plain)
            }
        }
        .padding(.top, 12)
        .refreshable {
            await readerVm.syncLibrary()
        }
    }
}

struct WishlistTabView: View {
    @ObservedObject var catalogVm: CatalogViewModel
    let onOpenBookDetails: (BookDto) -> Void

    private var savedBooks: [BookDto] {
        catalogVm.allBooks.filter { catalogVm.wishlistBookIds.contains($0.id) }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                Text("Wishlist")
                    .font(KqmTypography.editorialHeadline())
                if savedBooks.isEmpty {
                    EmptyCatalogNoticeView(message: "Tap the heart icon on any edition to save it to your study wishlist.")
                } else {
                    ForEach(savedBooks) { book in
                        BookRowCard(
                            book: book,
                            isWishlisted: true,
                            onSelect: { onOpenBookDetails(book) },
                            onToggleWishlist: { catalogVm.toggleWishlist(bookId: book.id) }
                        )
                    }
                }
            }
            .padding(16)
        }
    }
}

struct BookmarksListView: View {
    let bookmarks: [ReaderBookmark]

    var body: some View {
        List {
            if bookmarks.isEmpty {
                Text("No bookmarks saved yet.")
                    .foregroundStyle(.secondary)
            } else {
                ForEach(bookmarks) { item in
                    VStack(alignment: .leading, spacing: 4) {
                        Text(item.label).font(.headline)
                        if let excerpt = item.excerpt {
                            Text(excerpt)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                                .lineLimit(2)
                        }
                    }
                }
            }
        }
        .navigationTitle("Bookmarks")
    }
}

struct ReadingHistoryView: View {
    let libraryBooks: [LibraryBookRecord]
    let onOpenReader: (LibraryBookRecord) -> Void

    var body: some View {
        List(libraryBooks.sorted { $0.lastReadEpochMs > $1.lastReadEpochMs }) { book in
            Button {
                onOpenReader(book)
            } label: {
                VStack(alignment: .leading, spacing: 4) {
                    Text(book.title).font(.headline)
                    Text("\(Int(book.percentComplete))% complete • Page \(book.currentPage + 1) of \(book.totalPages)")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
            }
        }
        .navigationTitle("Reading History")
    }
}

struct NotificationsView: View {
    @State private var statusText: String = "APNs notifications alert you about new releases, device replacement approvals, and purchase updates."

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text(statusText)
                .font(.subheadline)
                .foregroundStyle(.secondary)

            Button("Enable Push Notifications") {
                UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .badge, .sound]) { granted, _ in
                    Task { @MainActor in
                        if granted {
                            UIApplication.shared.registerForRemoteNotifications()
                            statusText = "Push notifications enabled for JSS."
                        } else {
                            statusText = "Notification permission was declined. You can enable it in iOS Settings."
                        }
                    }
                }
            }
            .buttonStyle(.borderedProminent)
            .tint(KqmPalette.deepRed)

            Spacer()
        }
        .padding(16)
        .navigationTitle("Notifications")
    }
}

struct ProfileTabView: View {
    @ObservedObject var authVm: AuthViewModel
    let onNavigate: (ProfileDestination) -> Void

    enum ProfileDestination: Hashable {
        case devices, bookmarks, history, notifications, support, settings
    }

    var body: some View {
        List {
            Section {
                HStack(spacing: 12) {
                    Image("kqm_logo")
                        .resizable()
                        .scaledToFit()
                        .frame(width: 48, height: 48)
                        .clipShape(Circle())
                    VStack(alignment: .leading, spacing: 3) {
                        Text(authVm.email.isEmpty ? "Reader Account" : authVm.email)
                            .font(.headline)
                        Text("Active Device ID: \(authVm.activeDeviceId ?? "Registered")")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                }
                .padding(.vertical, 4)
            }

            Section("Reading & Devices") {
                Button("Device Management") { onNavigate(.devices) }
                Button("Bookmarks") { onNavigate(.bookmarks) }
                Button("Reading History") { onNavigate(.history) }
                Button("Notifications") { onNavigate(.notifications) }
            }

            Section("Help & Preferences") {
                Button("Support") { onNavigate(.support) }
                Button("Settings & Appearance") { onNavigate(.settings) }
            }
        }
    }
}

struct DeviceManagementView: View {
    @ObservedObject var authVm: AuthViewModel
    @State private var reason: String = ""

    var body: some View {
        List {
            Section("Bound Active Device") {
                Text("One Account = One Active Mobile Device")
                    .font(.headline)
                Text("Device ID: \(authVm.activeDeviceId ?? "Pending")")
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            }

            Section("Replacement Request History") {
                if authVm.replacementHistory.isEmpty {
                    Text("No replacement requests recorded.")
                        .foregroundStyle(.secondary)
                } else {
                    ForEach(authVm.replacementHistory) { req in
                        VStack(alignment: .leading, spacing: 4) {
                            Text("\(req.requestedDeviceModel) — \(req.status)")
                                .font(.headline)
                            Text(req.reason)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                    }
                }
            }

            Section("Request Device Transfer") {
                TextField("Reason for transfer", text: $reason)
                Button("Submit Transfer Request") {
                    Task {
                        await authVm.submitDeviceReplacement(reason: reason)
                        reason = ""
                    }
                }
                .disabled(authVm.isLoading || reason.count < 5)
            }
        }
        .navigationTitle("Device Management")
        .task {
            await authVm.loadDeviceHistory()
        }
    }
}

struct SupportView: View {
    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            Text("Knowledge of Quantum Medicine Support")
                .font(KqmTypography.editorialSubhead())
            Text("Official website: pathologyprasunna.com")
                .font(.subheadline.weight(.medium))
            Text("For order inquiries, missing entitlements, or lost-device approval assistance, please submit a device replacement request in Device Management or contact support through pathologyprasunna.com.")
                .font(.body)
                .foregroundStyle(.secondary)
            Spacer()
        }
        .padding(16)
        .navigationTitle("Support")
    }
}

struct SettingsView: View {
    @Binding var themeMode: AppThemeMode
    @ObservedObject var readerVm: ReaderViewModel
    let onPersistTheme: (AppThemeMode) -> Void
    let onLogout: () -> Void

    var body: some View {
        Form {
            Section("App Appearance") {
                Picker("Theme", selection: $themeMode) {
                    Text("Light (Default)").tag(AppThemeMode.light)
                    Text("Dark").tag(AppThemeMode.dark)
                }
                .onChange(of: themeMode) { _, next in
                    onPersistTheme(next)
                }
            }

            Section("Reader Comfort Defaults") {
                Picker("Paper Mode", selection: Binding(
                    get: { readerVm.readerPreferences.colorTheme },
                    set: { next in
                        var prefs = readerVm.readerPreferences
                        prefs.colorTheme = next
                        readerVm.updatePreferences(prefs)
                    }
                )) {
                    ForEach(ReaderColorTheme.allCases, id: \.self) { t in
                        Text(t.displayName).tag(t)
                    }
                }

                VStack(alignment: .leading) {
                    Text("Font Size: \(Int(readerVm.readerPreferences.fontSizePt)) pt")
                    Slider(
                        value: Binding(
                            get: { readerVm.readerPreferences.fontSizePt },
                            set: { val in
                                var prefs = readerVm.readerPreferences
                                prefs.fontSizePt = val
                                readerVm.updatePreferences(prefs)
                            }
                        ),
                        in: 14...28,
                        step: 1
                    )
                }
            }

            Section {
                Button("Sign Out of JSS", role: .destructive, action: onLogout)
            }
        }
        .navigationTitle("Settings")
    }
}
