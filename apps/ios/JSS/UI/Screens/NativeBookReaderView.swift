import JSSCore
import SwiftUI

struct NativeBookReaderView: View {
    @ObservedObject var readerVm: ReaderViewModel
    @EnvironmentObject private var captureProtection: CaptureProtectionManager
    let onClose: () -> Void

    @State private var showToc = false
    @State private var showSearch = false
    @State private var showSettingsSheet = false
    @State private var showNoteDialog = false
    @State private var noteInput = ""
    @State private var searchInput = ""

    var body: some View {
        let palette = ReaderThemeColors.forTheme(readerVm.readerPreferences.colorTheme)

        ZStack {
            palette.background.ignoresSafeArea()

            VStack(spacing: 0) {
                if !readerVm.isFullScreen {
                    HStack {
                        Button(action: onClose) {
                            Image(systemName: "chevron.left")
                        }
                        Text(readerVm.activeBookTitle)
                            .font(.subheadline.weight(.semibold))
                            .lineLimit(1)
                        Spacer()
                        Button { showSearch = true } label: { Image(systemName: "magnifyingglass") }
                        Button { showToc = true } label: { Image(systemName: "list.bullet") }
                        Button { readerVm.addBookmark() } label: { Image(systemName: "bookmark") }
                        Button { showNoteDialog = true } label: { Image(systemName: "note.text.badge.plus") }
                        Button { showSettingsSheet = true } label: { Image(systemName: "textformat.size") }
                    }
                    .foregroundStyle(palette.ink)
                    .padding(.horizontal, 14)
                    .padding(.vertical, 10)
                }

                if readerVm.isLoadingBook {
                    Spacer()
                    ProgressView("Unlocking protected edition...")
                        .tint(KqmPalette.deepRed)
                    Spacer()
                } else if let error = readerVm.errorMessage {
                    Spacer()
                    VStack(spacing: 12) {
                        Image(systemName: "exclamationmark.triangle.fill")
                            .font(.largeTitle)
                            .foregroundStyle(.red)
                        Text(error)
                            .multilineTextAlignment(.center)
                            .padding(.horizontal)
                        Button("Close Reader", action: onClose)
                            .buttonStyle(.borderedProminent)
                            .tint(KqmPalette.deepRed)
                    }
                    Spacer()
                } else {
                    GeometryReader { geo in
                        ZStack {
                            if readerVm.format == "PDF" {
                                if let image = readerVm.renderPdfPageImage(at: readerVm.currentPage, targetWidth: geo.size.width) {
                                    Image(uiImage: image)
                                        .resizable()
                                        .scaledToFit()
                                        .padding(.horizontal, readerVm.readerPreferences.horizontalMarginPt)
                                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                                }
                            } else {
                                ScrollView {
                                    let text = readerVm.epubPages.indices.contains(readerVm.currentPage)
                                        ? readerVm.epubPages[readerVm.currentPage]
                                        : ""
                                    Text(text)
                                        .font(.system(size: readerVm.readerPreferences.fontSizePt, weight: .regular, design: .serif))
                                        .lineSpacing((readerVm.readerPreferences.lineSpacingMultiplier - 1.0) * 10.0)
                                        .foregroundStyle(palette.ink)
                                        .padding(.horizontal, readerVm.readerPreferences.horizontalMarginPt)
                                        .padding(.vertical, 18)
                                        .frame(maxWidth: .infinity, alignment: .leading)
                                }
                            }

                            // Invisible left/center/right tap zones for effortless page turn or fullscreen toggle
                            HStack(spacing: 0) {
                                Color.clear
                                    .contentShape(Rectangle())
                                    .onTapGesture {
                                        readerVm.setPage(readerVm.currentPage - 1)
                                    }
                                Color.clear
                                    .contentShape(Rectangle())
                                    .onTapGesture {
                                        readerVm.toggleFullScreen()
                                    }
                                Color.clear
                                    .contentShape(Rectangle())
                                    .onTapGesture {
                                        readerVm.setPage(readerVm.currentPage + 1)
                                    }
                            }
                        }
                        .gesture(
                            DragGesture(minimumDistance: 40)
                                .onEnded { value in
                                    if value.translation.width < -50 {
                                        readerVm.setPage(readerVm.currentPage + 1)
                                    } else if value.translation.width > 50 {
                                        readerVm.setPage(readerVm.currentPage - 1)
                                    }
                                }
                        )
                    }
                }

                if !readerVm.isFullScreen {
                    VStack(spacing: 6) {
                        Slider(
                            value: Binding(
                                get: { Double(readerVm.currentPage) },
                                set: { readerVm.setPage(Int($0)) }
                            ),
                            in: 0...Double(max(1, readerVm.totalPages - 1)),
                            step: 1
                        )
                        .tint(KqmPalette.deepRed)

                        HStack {
                            Button("Prev") { readerVm.setPage(readerVm.currentPage - 1) }
                                .disabled(readerVm.currentPage == 0)
                            Spacer()
                            let pct = Int((Double(readerVm.currentPage + 1) / Double(max(1, readerVm.totalPages))) * 100)
                            Text("Page \(readerVm.currentPage + 1) of \(readerVm.totalPages) • \(pct)%")
                                .font(.caption)
                                .foregroundStyle(palette.ink.opacity(0.75))
                            Spacer()
                            Button("Next") { readerVm.setPage(readerVm.currentPage + 1) }
                                .disabled(readerVm.currentPage >= readerVm.totalPages - 1)
                        }
                    }
                    .foregroundStyle(palette.ink)
                    .padding(.horizontal, 16)
                    .padding(.vertical, 8)
                }
            }

            if captureProtection.screenshotNoticeVisible {
                VStack {
                    Text("Screenshot detected — edition content is licensed for personal single-device study only.")
                        .font(.caption.weight(.semibold))
                        .padding(10)
                        .background(KqmPalette.deepRed, in: Capsule())
                        .foregroundStyle(.white)
                    Spacer()
                }
                .padding(.top, 52)
            }

            if captureProtection.shouldObscureProtectedContent {
                PrivacyCaptureVeil(
                    message: "Book content is hidden during screen recording, AirPlay mirroring, or background app switching."
                )
            }
        }
        .statusBarHidden(readerVm.isFullScreen)
        .sheet(isPresented: $showToc) {
            NavigationStack {
                List {
                    Section("Chapters") {
                        ForEach(readerVm.chapters) { chapter in
                            Button("\(chapter.title) (p. \(chapter.startPageIndex + 1))") {
                                readerVm.setPage(chapter.startPageIndex)
                                showToc = false
                            }
                        }
                    }
                    Section("Book Notes") {
                        ForEach(readerVm.notesForActiveBook()) { note in
                            VStack(alignment: .leading) {
                                Text("Page \(note.pageIndex + 1)").font(.caption.bold())
                                Text(note.noteText).font(.subheadline)
                            }
                        }
                    }
                }
                .navigationTitle("Contents & Notes")
            }
        }
        .sheet(isPresented: $showSearch) {
            NavigationStack {
                VStack {
                    HStack {
                        TextField("Find in book...", text: $searchInput)
                            .textFieldStyle(.roundedBorder)
                        Button("Search") {
                            readerVm.searchInsideBook(query: searchInput)
                        }
                    }
                    .padding()

                    List(readerVm.searchMatches, id: \.pageIndex) { match in
                        Button {
                            readerVm.setPage(match.pageIndex)
                            showSearch = false
                        } label: {
                            VStack(alignment: .leading) {
                                Text("Page \(match.pageIndex + 1)").font(.caption.bold())
                                Text(match.snippet).font(.caption).foregroundStyle(.secondary)
                            }
                        }
                    }
                }
                .navigationTitle("Search Inside Book")
            }
        }
        .sheet(isPresented: $showSettingsSheet) {
            NavigationStack {
                Form {
                    Section("Reading Surface") {
                        Picker("Mode", selection: Binding(
                            get: { readerVm.readerPreferences.colorTheme },
                            set: { next in
                                var p = readerVm.readerPreferences
                                p.colorTheme = next
                                readerVm.updatePreferences(p)
                            }
                        )) {
                            ForEach(ReaderColorTheme.allCases, id: \.self) { mode in
                                Text(mode.displayName).tag(mode)
                            }
                        }
                        .pickerStyle(.segmented)
                    }
                    Section("Typography & Layout") {
                        VStack(alignment: .leading) {
                            Text("Font Size: \(Int(readerVm.readerPreferences.fontSizePt)) pt")
                            Slider(value: Binding(
                                get: { readerVm.readerPreferences.fontSizePt },
                                set: { v in var p = readerVm.readerPreferences; p.fontSizePt = v; readerVm.updatePreferences(p) }
                            ), in: 14...28, step: 1)
                        }
                        VStack(alignment: .leading) {
                            Text("Side Margins: \(Int(readerVm.readerPreferences.horizontalMarginPt)) pt")
                            Slider(value: Binding(
                                get: { readerVm.readerPreferences.horizontalMarginPt },
                                set: { v in var p = readerVm.readerPreferences; p.horizontalMarginPt = v; readerVm.updatePreferences(p) }
                            ), in: 12...48, step: 2)
                        }
                        VStack(alignment: .leading) {
                            Text("Line Spacing: \(String(format: "%.2fx", readerVm.readerPreferences.lineSpacingMultiplier))")
                            Slider(value: Binding(
                                get: { readerVm.readerPreferences.lineSpacingMultiplier },
                                set: { v in var p = readerVm.readerPreferences; p.lineSpacingMultiplier = v; readerVm.updatePreferences(p) }
                            ), in: 1.15...2.0, step: 0.05)
                        }
                    }
                }
                .navigationTitle("Reader Display")
            }
            .presentationDetents([.medium])
        }
        .alert("Add Study Note (Page \(readerVm.currentPage + 1))", isPresented: $showNoteDialog) {
            TextField("Your Pathology study note...", text: $noteInput)
            Button("Save Note") {
                readerVm.addNote(text: noteInput)
                noteInput = ""
            }
            Button("Cancel", role: .cancel) {}
        }
    }
}
