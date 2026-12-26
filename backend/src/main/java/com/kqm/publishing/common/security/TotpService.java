package com.kqm.publishing.common.security;

import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

@Service
public class TotpService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int STEP_SECONDS = 30;
    private static final int DIGITS = 6;

    public String generateSecret() {
        byte[] bytes = new byte[20];
        RANDOM.nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    public String generateCurrentCode(String base64Secret) {
        long counter = Instant.now().getEpochSecond() / STEP_SECONDS;
        return computeTotp(Base64.getDecoder().decode(base64Secret), counter);
    }

    public boolean verifyCode(String base64Secret, String code) {
        if (base64Secret == null || base64Secret.isBlank() || code == null || !code.matches("\\d{6}")) {
            return false;
        }
        byte[] key = Base64.getDecoder().decode(base64Secret);
        long currentBucket = Instant.now().getEpochSecond() / STEP_SECONDS;
        // Allow +-1 time step window for clock skew
        for (long offset = -1; offset <= 1; offset++) {
            String candidate = computeTotp(key, currentBucket + offset);
            if (candidate.equals(code)) {
                return true;
            }
        }
        return false;
    }

    private String computeTotp(byte[] key, long counter) {
        try {
            byte[] data = ByteBuffer.allocate(8).putLong(counter).array();
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(data);
            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                | ((hash[offset + 1] & 0xFF) << 16)
                | ((hash[offset + 2] & 0xFF) << 8)
                | (hash[offset + 3] & 0xFF);
            int otp = binary % (int) Math.pow(10, DIGITS);
            return String.format("%06d", otp);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to compute TOTP", ex);
        }
    }
}
