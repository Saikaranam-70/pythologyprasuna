package com.kqm.jss.security

import android.content.Context
import android.os.Build
import android.os.Debug
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class DeviceSecurityReport(
    val isRootSuspected: Boolean,
    val isDebuggerAttached: Boolean,
    val isEmulator: Boolean,
    val attestationLabel: String
)

@Singleton
class SecurityIntegrityChecker @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val knownRootPaths = listOf(
        "/system/app/Superuser.apk",
        "/sbin/su",
        "/system/bin/su",
        "/system/xbin/su",
        "/data/local/xbin/su",
        "/data/local/bin/su",
        "/system/sd/xbin/su"
    )

    fun evaluateDeviceIntegrity(): DeviceSecurityReport {
        val rootDetected = knownRootPaths.any { File(it).exists() } ||
            (Build.TAGS?.contains("test-keys") == true)
        val debugger = Debug.isDebuggerConnected() || Debug.waitingForDebugger()
        val emulator = Build.FINGERPRINT.contains("generic") ||
            Build.MODEL.contains("Emulator") ||
            Build.MODEL.contains("Android SDK built for")

        val label = if (rootDetected) "FLAGGED" else "VERIFIED"
        return DeviceSecurityReport(
            isRootSuspected = rootDetected,
            isDebuggerAttached = debugger,
            isEmulator = emulator,
            attestationLabel = label
        )
    }
}
