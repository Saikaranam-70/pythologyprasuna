import Combine
import SwiftUI
import UIKit

/// Monitors iOS screen recording/mirroring (`UIScreen.isCaptured`), screenshot notifications,
/// and app-switcher transitions. Because iOS does not expose an API to block hardware screenshots,
/// this manager obscures protected content immediately during capture or backgrounding.
@MainActor
final class CaptureProtectionManager: ObservableObject {

    @Published private(set) var isScreenCaptured: Bool = false
    @Published private(set) var isAppInactiveOrBackgrounded: Bool = false
    @Published private(set) var screenshotNoticeVisible: Bool = false

    private var cancellables: Set<AnyCancellable> = []

    var shouldObscureProtectedContent: Bool {
        isScreenCaptured || isAppInactiveOrBackgrounded
    }

    init() {
        isScreenCaptured = currentCaptureState()

        NotificationCenter.default.publisher(for: UIScreen.capturedDidChangeNotification)
            .receive(on: RunLoop.main)
            .sink { [weak self] _ in
                guard let self else { return }
                self.isScreenCaptured = self.currentCaptureState()
            }
            .store(in: &cancellables)

        NotificationCenter.default.publisher(for: UIApplication.userDidTakeScreenshotNotification)
            .receive(on: RunLoop.main)
            .sink { [weak self] _ in
                guard let self else { return }
                self.screenshotNoticeVisible = true
                Task { @MainActor [weak self] in
                    try? await Task.sleep(for: .seconds(4))
                    self?.screenshotNoticeVisible = false
                }
            }
            .store(in: &cancellables)
    }

    func updateScenePhase(_ phase: ScenePhase) {
        isAppInactiveOrBackgrounded = (phase != .active)
    }

    private func currentCaptureState() -> Bool {
        UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .contains { $0.screen.isCaptured }
    }
}
