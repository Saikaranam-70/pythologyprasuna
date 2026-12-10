# JSS Native iOS Application (`com.kqm.jss`)

Official native Swift + SwiftUI iOS client for **Knowledge of Quantum Medicine** (`pathologyprasunna.com`), guided by **Dr. Siva Kumar** (`MBBS, MD (Pathology)` — Professor of Pathology, 14 Years Teaching Experience).

## Architecture & Security Highlights
- **UI & Architecture:** Native Swift 5.10 / SwiftUI (iOS 17+), MVVM + Clean Architecture, Swift Concurrency, `PDFKit` + pure-Swift `EpubPackageParser` (zero WebViews).
- **Content Protection:**
  - Keychain (`kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly`) holds the persistent `installationSecret` across reinstallations, OAuth/JWT tokens, and the AES-256-GCM symmetric master key.
  - Downloaded protected editions are encrypted with `CryptoKit` (`AES.GCM`) and written with `FileProtectionType.complete` + `isExcludedFromBackup`.
  - `CaptureProtectionManager` monitors `UIScreen.capturedDidChangeNotification` (screen recording & AirPlay mirroring), `UIApplication.userDidTakeScreenshotNotification`, and `scenePhase` app-switcher transitions to veil sensitive OTP/reader surfaces. *(Note: iOS does not provide a public OS API to block hardware screenshots outright; immediate capture obscuring + auditing is implemented.)*
  - `AppAttestManager` integrates Apple DeviceCheck `DCAppAttestService` + jailbreak/debugger heuristics (`SecurityIntegrityChecker`).
  - `CertificatePinningDelegate` enforces SPKI SHA-256 pinning against `api.pathologyprasunna.com` in Release builds.

## Building on macOS (Xcode 16+)
1. Install XcodeGen (`brew install xcodegen`).
2. Inside `apps/ios`, generate `JSS.xcodeproj`:
   ```bash
   xcodegen generate
   ```
3. Run unit tests:
   ```bash
   swift test
   xcodebuild test -project JSS.xcodeproj -scheme JSS -destination 'platform=iOS Simulator,name=iPhone 16'
   ```
4. Before TestFlight / App Store submission:
   - Replace the placeholder SPKI SHA-256 hash in `JSS/Security/CertificatePinningDelegate.swift`.
   - Set `DEVELOPMENT_TEAM` in `project.yml` and switch `aps-environment` / `appattest-environment` in `JSS/Resources/JSS.entitlements` to `production`.
