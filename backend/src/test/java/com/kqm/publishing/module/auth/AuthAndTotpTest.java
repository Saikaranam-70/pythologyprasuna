package com.kqm.publishing.module.auth;

import com.kqm.publishing.common.config.AppProperties;
import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.common.security.JwtService;
import com.kqm.publishing.common.security.TotpService;
import com.kqm.publishing.module.auth.service.OtpStoreService;
import com.kqm.publishing.module.auth.service.RefreshTokenStoreService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class AuthAndTotpTest {
    private AppProperties props;
    private OtpStoreService otpStore;
    private TotpService totpService;
    private JwtService jwtService;
    private RefreshTokenStoreService refreshStore;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setup() {
        props = new AppProperties(
            new AppProperties.Brand("KNOWLEDGE OF QUANTUM MEDICINE", "pathologyprasunna.com", "JSS", "support@pathologyprasunna.com"),
            new AppProperties.Cors(List.of("http://localhost:3000")),
            new AppProperties.Security("0123456789abcdef0123456789abcdef0123456789abcdef", 900, 3600, 600, 60, 3, true),
            new AppProperties.Razorpay("rzp_test_1", "secret_test_1", "wh_secret_1"),
            new AppProperties.Storage("minio", "http://localhost:9000", "ap-south-1", "", "", "pub", "priv", 300),
            new AppProperties.Notifications(false, "noreply@pathologyprasunna.com", false, false)
        );
        otpStore = new OtpStoreService(mock(ObjectProvider.class), props);
        totpService = new TotpService();
        jwtService = new JwtService(props);
        refreshStore = new RefreshTokenStoreService(mock(ObjectProvider.class), props);
    }

    @Test
    void otpIsSingleUseAndEnforcesCooldown() {
        String code = otpStore.createOtp("reader@pathologyprasunna.com");
        assertTrue(code.matches("\\d{6}"));

        // Cooldown prevents immediate resend
        assertThrows(AppException.class, () -> otpStore.createOtp("reader@pathologyprasunna.com"));

        // First verify succeeds
        otpStore.verifyAndConsumeOtp("reader@pathologyprasunna.com", code);

        // Replay of same OTP fails (single-use)
        assertThrows(AppException.class, () -> otpStore.verifyAndConsumeOtp("reader@pathologyprasunna.com", code));
    }

    @Test
    void totpSecretGeneratesValidCodeAndRejectsBadCode() {
        String secret = totpService.generateSecret();
        String code = totpService.generateCurrentCode(secret);
        assertTrue(totpService.verifyCode(secret, code));
        assertFalse(totpService.verifyCode(secret, "000000"));
    }

    @Test
    void refreshTokenRotationAndFamilyRevocation() {
        String rt1 = refreshStore.issueRefreshToken("u1", "a@b.com", "CUSTOMER", "dev-1", "fam-1");
        var session = refreshStore.rotateAndConsume(rt1);
        assertEquals("u1", session.userId());

        // Reuse of consumed refresh token is rejected
        assertThrows(AppException.class, () -> refreshStore.rotateAndConsume(rt1));

        // Issuing another token in fam-1 and revoking family blocks rotation
        String rt2 = refreshStore.issueRefreshToken("u1", "a@b.com", "CUSTOMER", "dev-1", "fam-1");
        refreshStore.revokeFamily("fam-1");
        assertThrows(AppException.class, () -> refreshStore.rotateAndConsume(rt2));

        // JWT roundtrip preserves deviceId
        String jwt = jwtService.issueCustomerAccessToken("u1", "a@b.com", "dev-1");
        var claims = jwtService.parseAndVerify(jwt);
        assertEquals("dev-1", claims.get("deviceId", String.class));
    }
}
