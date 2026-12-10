import SwiftUI

struct SplashView: View {
    let onFinished: () -> Void

    var body: some View {
        ZStack {
            Color(uiColor: .systemBackground).ignoresSafeArea()
            VStack(spacing: 16) {
                Image("kqm_logo")
                    .resizable()
                    .scaledToFit()
                    .frame(width: 136, height: 136)
                    .background(Color.white)
                    .clipShape(Circle())
                    .overlay(Circle().stroke(KqmPalette.richGold, lineWidth: 2))

                Text("JSS")
                    .font(KqmTypography.editorialLarge())
                    .foregroundStyle(KqmPalette.deepRed)

                Text("KNOWLEDGE OF QUANTUM MEDICINE")
                    .font(.caption.weight(.semibold))
                    .tracking(1.1)
                    .multilineTextAlignment(.center)

                Text("Dr. Siva Kumar • MBBS, MD (Pathology)")
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            }
            .padding(24)
        }
        .task {
            try? await Task.sleep(for: .milliseconds(900))
            onFinished()
        }
    }
}

struct OnboardingView: View {
    let onContinue: () -> Void

    var body: some View {
        VStack(spacing: 24) {
            Spacer()
            Image("kqm_logo")
                .resizable()
                .scaledToFit()
                .frame(width: 120, height: 120)
                .background(Color.white)
                .clipShape(Circle())
                .overlay(Circle().stroke(KqmPalette.richGold, lineWidth: 2))

            Text("Welcome to JSS")
                .font(KqmTypography.editorialLarge())

            Text("Your dedicated educational reader from Knowledge of Quantum Medicine — guided by Dr. Siva Kumar, Professor of Pathology (14 Years of Teaching Experience).")
                .font(.body)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)

            VStack(alignment: .leading, spacing: 8) {
                Label("Protected Digital Editions", systemImage: "lock.shield.fill")
                    .font(.headline)
                    .foregroundStyle(KqmPalette.deepRed)
                Text("One active mobile device per account with comfortable Day, Sepia, and Night reading modes, bookmarks, highlights, and reading progress sync.")
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            }
            .padding()
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 16))

            Spacer()

            Button(action: onContinue) {
                Text("Get Started")
                    .font(.headline)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 14)
            }
            .buttonStyle(.borderedProminent)
            .tint(KqmPalette.deepRed)
        }
        .padding(24)
    }
}

struct EmailLoginView: View {
    @ObservedObject var authVm: AuthViewModel

    var body: some View {
        ScrollView {
            VStack(spacing: 20) {
                Spacer(minLength: 48)
                Image("kqm_logo")
                    .resizable()
                    .scaledToFit()
                    .frame(width: 88, height: 88)
                    .background(Color.white)
                    .clipShape(Circle())

                Text("Sign In to JSS")
                    .font(KqmTypography.editorialHeadline())

                Text("Use the email associated with your pathologyprasunna.com account.")
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                    .multilineTextAlignment(.center)

                TextField("Email Address", text: $authVm.email)
                    .textInputAutocapitalization(.never)
                    .keyboardType(.emailAddress)
                    .autocorrectionDisabled()
                    .padding()
                    .background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 12))

                if let error = authVm.errorMessage {
                    Text(error)
                        .font(.footnote)
                        .foregroundStyle(.red)
                }

                Button {
                    Task { await authVm.requestOtp() }
                } label: {
                    Text(authVm.isLoading ? "Sending Code..." : "Send Verification OTP")
                        .font(.headline)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 14)
                }
                .buttonStyle(.borderedProminent)
                .tint(KqmPalette.deepRed)
                .disabled(authVm.isLoading)
            }
            .padding(24)
        }
    }
}

struct OtpVerificationView: View {
    @ObservedObject var authVm: AuthViewModel
    @EnvironmentObject private var captureProtection: CaptureProtectionManager

    var body: some View {
        ZStack {
            VStack(spacing: 20) {
                Image(systemName: "checkmark.shield.fill")
                    .font(.system(size: 46))
                    .foregroundStyle(KqmPalette.deepRed)

                Text("Enter 6-Digit OTP")
                    .font(KqmTypography.editorialHeadline())

                Text("Sent to \(authVm.email)")
                    .font(.subheadline)
                    .foregroundStyle(.secondary)

                TextField("6-Digit Code", text: $authVm.otp)
                    .keyboardType(.numberPad)
                    .multilineTextAlignment(.center)
                    .font(.title3.monospacedDigit())
                    .padding()
                    .background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 12))

                if let error = authVm.errorMessage {
                    Text(error)
                        .font(.footnote)
                        .foregroundStyle(.red)
                }

                Button {
                    Task { await authVm.verifyOtpAndBindDevice() }
                } label: {
                    Text(authVm.isLoading ? "Verifying..." : "Verify & Bind Device")
                        .font(.headline)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 14)
                }
                .buttonStyle(.borderedProminent)
                .tint(KqmPalette.deepRed)
                .disabled(authVm.isLoading)

                Button("Resend OTP") {
                    Task { await authVm.requestOtp() }
                }
                .disabled(authVm.isLoading)
            }
            .padding(24)

            if captureProtection.shouldObscureProtectedContent {
                PrivacyCaptureVeil(message: "Verification codes are hidden while screen recording or app switching is active.")
            }
        }
    }
}

struct DeviceVerificationView: View {
    @ObservedObject var authVm: AuthViewModel
    let onUseDifferentAccount: () -> Void
    @State private var reason: String = ""

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 18) {
                Image(systemName: "iphone.badge.exclamationmark")
                    .font(.system(size: 46))
                    .foregroundStyle(KqmPalette.deepRed)

                Text("One Active Device Policy")
                    .font(KqmTypography.editorialHeadline())

                Text("Your account already has an active JSS installation bound to \(authVm.existingDeviceModel ?? "another mobile device"). Reinstalling JSS does not grant an additional device slot.")
                    .font(.body)
                    .foregroundStyle(.secondary)

                if authVm.replacementSubmitted {
                    VStack(alignment: .leading, spacing: 8) {
                        Text("Replacement Request Submitted")
                            .font(.headline)
                            .foregroundStyle(KqmPalette.deepRed)
                        Text("An administrator will review your request. Upon approval, your previous device will be revoked and this iPhone/iPad will be activated.")
                            .font(.subheadline)
                    }
                    .padding()
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 14))
                } else {
                    TextField("Reason (e.g., Lost previous phone / Upgraded iPhone)", text: $reason, axis: .vertical)
                        .lineLimit(3...5)
                        .padding()
                        .background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 12))

                    if let error = authVm.errorMessage {
                        Text(error)
                            .font(.footnote)
                            .foregroundStyle(.red)
                    }

                    Button {
                        Task { await authVm.submitDeviceReplacement(reason: reason) }
                    } label: {
                        Text(authVm.isLoading ? "Submitting..." : "Request Device Replacement")
                            .font(.headline)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 14)
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(KqmPalette.deepRed)
                    .disabled(authVm.isLoading)
                }

                Button("Use Different Account", action: onUseDifferentAccount)
                    .frame(maxWidth: .infinity)
                    .buttonStyle(.bordered)
            }
            .padding(24)
        }
    }
}

struct PrivacyCaptureVeil: View {
    let message: String

    var body: some View {
        ZStack {
            Rectangle().fill(.ultraThickMaterial).ignoresSafeArea()
            VStack(spacing: 14) {
                Image(systemName: "eye.slash.fill")
                    .font(.system(size: 40))
                    .foregroundStyle(KqmPalette.deepRed)
                Text("Protected Reading Screen")
                    .font(KqmTypography.editorialSubhead())
                Text(message)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                    .multilineTextAlignment(.center)
                    .padding(.horizontal, 28)
            }
        }
    }
}
