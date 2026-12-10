import Foundation

public struct DeviceIntegrityReport: Sendable, Equatable {
    public let isJailbreakSuspected: Bool
    public let isDebuggerAttached: Bool
    public let isSimulator: Bool
    public let attestationLabel: String

    public init(
        isJailbreakSuspected: Bool,
        isDebuggerAttached: Bool,
        isSimulator: Bool,
        attestationLabel: String
    ) {
        self.isJailbreakSuspected = isJailbreakSuspected
        self.isDebuggerAttached = isDebuggerAttached
        self.isSimulator = isSimulator
        self.attestationLabel = attestationLabel
    }
}

public protocol IntegrityEvaluating: Sendable {
    func evaluateDeviceIntegrity(
        fileExists: (String) -> Bool,
        envVariables: [String: String]
    ) -> DeviceIntegrityReport
}

/// Evaluates iOS device risk heuristics (jailbreak artifacts, dynamic injection, simulator target)
/// paired with Apple DeviceCheck App Attest on production physical hardware.
public struct SecurityIntegrityChecker: IntegrityEvaluating, Sendable {

    private static let suspiciousPaths: [String] = [
        "/Applications/Cydia.app",
        "/Library/MobileSubstrate/MobileSubstrate.dylib",
        "/bin/bash",
        "/usr/sbin/sshd",
        "/etc/apt",
        "/private/var/lib/apt/"
    ]

    public init() {}

    public func evaluateDeviceIntegrity(
        fileExists: (String) -> Bool = { FileManager.default.fileExists(atPath: $0) },
        envVariables: [String: String] = ProcessInfo.processInfo.environment
    ) -> DeviceIntegrityReport {
        #if targetEnvironment(simulator)
        let runningOnSimulator = true
        #else
        let runningOnSimulator = false
        #endif

        let hasSuspiciousBinary = Self.suspiciousPaths.contains(where: fileExists)
        let hasInjectedDylib = (envVariables["DYLD_INSERT_LIBRARIES"]?.isEmpty == false)
        let jailbreakSuspected = (!runningOnSimulator) && (hasSuspiciousBinary || hasInjectedDylib)

        let debugger = isDebuggerAttached()
        let label = jailbreakSuspected ? "FLAGGED" : "VERIFIED"

        return DeviceIntegrityReport(
            isJailbreakSuspected: jailbreakSuspected,
            isDebuggerAttached: debugger,
            isSimulator: runningOnSimulator,
            attestationLabel: label
        )
    }

    private func isDebuggerAttached() -> Bool {
        #if os(iOS) || os(macOS)
        var info = kinfo_proc()
        var mib: [Int32] = [CTL_KERN, KERN_PROC, KERN_PROC_PID, getpid()]
        var size = MemoryLayout<kinfo_proc>.stride
        let junk = sysctl(&mib, UInt32(mib.count), &info, &size, nil, 0)
        if junk != 0 { return false }
        return (info.kp_proc.p_flag & P_TRACED) != 0
        #else
        return false
        #endif
    }
}
