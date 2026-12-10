import JSSCore
import SwiftUI
import UIKit
import UserNotifications

final class JssAppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate {

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        UNUserNotificationCenter.current().delegate = self
        return true
    }

    func application(
        _ application: UIApplication,
        didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data
    ) {
        let hex = deviceToken.map { String(format: "%02x", $0) }.joined()
        UserDefaults.standard.set(hex, forKey: "kqm_jss_apns_token")
    }
}

@main
struct JssApp: App {

    @UIApplicationDelegateAdaptor(JssAppDelegate.self) private var appDelegate
    @Environment(\.scenePhase) private var scenePhase

    @StateObject private var captureProtection = CaptureProtectionManager()
    @StateObject private var authVm = AuthViewModel()
    @StateObject private var catalogVm = CatalogViewModel()
    @StateObject private var readerVm = ReaderViewModel()

    @State private var themeMode: AppThemeMode = LocalStore.shared.themeMode

    var body: some Scene {
        WindowGroup {
            JssRootNavigationView(
                themeMode: $themeMode,
                onPersistTheme: { next in
                    themeMode = next
                    LocalStore.shared.themeMode = next
                }
            )
            .environmentObject(captureProtection)
            .environmentObject(authVm)
            .environmentObject(catalogVm)
            .environmentObject(readerVm)
            .preferredColorScheme(themeMode == .dark ? .dark : .light)
            .onChange(of: scenePhase) { _, nextPhase in
                captureProtection.updateScenePhase(nextPhase)
            }
        }
    }
}
