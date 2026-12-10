import Foundation
@testable import JSSCore
import XCTest

final class JssCoreTests: XCTestCase {

    func testProtectedBookCipherRoundtripAndWrongKeyRejected() throws {
        let key = ProtectedBookCipher.generateSymmetricKeyData()
        let wrongKey = ProtectedBookCipher.generateSymmetricKeyData()
        let samplePayload = Data("Knowledge of Quantum Medicine - Pathology Edition".utf8)

        let encrypted = try ProtectedBookCipher.encrypt(samplePayload, keyData: key)
        XCTAssertNotEqual(encrypted, samplePayload)

        let decrypted = try ProtectedBookCipher.decrypt(encrypted, keyData: key)
        XCTAssertEqual(decrypted, samplePayload)

        XCTAssertThrowsError(try ProtectedBookCipher.decrypt(encrypted, keyData: wrongKey))
        XCTAssertThrowsError(try ProtectedBookCipher.encrypt(samplePayload, keyData: Data([1, 2, 3])))
    }

    func testSecurityIntegrityCheckerFlagsTamperedEnvironment() {
        let checker = SecurityIntegrityChecker()

        let clean = checker.evaluateDeviceIntegrity(
            fileExists: { _ in false },
            envVariables: [:]
        )
        XCTAssertFalse(clean.isJailbreakSuspected)
        XCTAssertEqual(clean.attestationLabel, "VERIFIED")

        let cydiaDetected = checker.evaluateDeviceIntegrity(
            fileExists: { $0 == "/Applications/Cydia.app" },
            envVariables: [:]
        )
        #if !targetEnvironment(simulator)
        XCTAssertTrue(cydiaDetected.isJailbreakSuspected)
        XCTAssertEqual(cydiaDetected.attestationLabel, "FLAGGED")
        #endif

        let dylibInjected = checker.evaluateDeviceIntegrity(
            fileExists: { _ in false },
            envVariables: ["DYLD_INSERT_LIBRARIES": "/usr/lib/evil.dylib"]
        )
        #if !targetEnvironment(simulator)
        XCTAssertTrue(dylibInjected.isJailbreakSuspected)
        XCTAssertEqual(dylibInjected.attestationLabel, "FLAGGED")
        #endif
    }

    func testEpubParserStripsHtmlAndPaginatesChapters() {
        let html = """
        <html><head><title>General Pathology</title></head>
        <body><h1>Cellular Adaptation</h1><p>Hypertrophy and hyperplasia mechanisms in clinical pathology.</p></body></html>
        """
        let cleaned = EpubPackageParser.sanitizeHtml(html)
        XCTAssertTrue(cleaned.contains("Cellular Adaptation"))
        XCTAssertFalse(cleaned.contains("<h1>"))

        let chapterLong = String(repeating: "Pathology clinical correlation study note. ", count: 40)
        let parsed = EpubPackageParser.paginate(
            chapters: [
                ("Chapter 1", chapterLong),
                ("Chapter 2", "Second chapter summary content.")
            ],
            maxCharactersPerPage: 400
        )
        XCTAssertGreaterThan(parsed.pages.count, 2)
        XCTAssertEqual(parsed.chapters.count, 2)
        XCTAssertEqual(parsed.chapters[0].startPageIndex, 0)
        XCTAssertGreaterThan(parsed.chapters[1].startPageIndex, 0)
    }

    func testBackendEnvelopeAndBookDtoDecoding() throws {
        let json = """
        {
          "success": true,
          "data": {
            "activated": false,
            "conflictDetected": true,
            "deviceId": null,
            "deviceAccessToken": null,
            "deviceRefreshToken": null,
            "existingDeviceModel": "Samsung SM_A176B",
            "existingDeviceLastSeenAt": "2026-12-09T09:00:00Z"
          },
          "error": null
        }
        """.data(using: .utf8)!

        let decoded = try JSONDecoder().decode(ApiEnvelope<RegisterDeviceResult>.self, from: json)
        XCTAssertTrue(decoded.success)
        XCTAssertEqual(decoded.data?.conflictDetected, true)
        XCTAssertEqual(decoded.data?.existingDeviceModel, "Samsung SM_A176B")
    }
}
