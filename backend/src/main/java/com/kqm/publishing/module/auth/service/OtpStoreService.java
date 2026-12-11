package com.kqm.publishing.module.auth.service;

import com.kqm.publishing.common.config.AppProperties;
import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.common.security.HmacUtil;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class OtpStoreService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final StringRedisTemplate redis;
    private final AppProperties properties;

    @Value("${app.security.dev-fixed-otp:}")
    private String devFixedOtp = "";

    private record LocalOtp(String hash, int attempts, Instant expiresAt, Instant cooldownUntil) {}
    private final Map<String, LocalOtp> localStore = new ConcurrentHashMap<>();

    public OtpStoreService(ObjectProvider<StringRedisTemplate> redisProvider, AppProperties properties) {
        this.redis = redisProvider.getIfAvailable();
        this.properties = properties;
    }

    public String createOtp(String normalizedEmail) {
        String cooldownKey = "otp:cooldown:" + normalizedEmail;
        String otpKey = "otp:code:" + normalizedEmail;
        String attemptsKey = "otp:attempts:" + normalizedEmail;

        String code = (!properties.notifications().mailEnabled()
            && devFixedOtp != null
            && devFixedOtp.matches("\\d{6}"))
            ? devFixedOtp
            : String.format("%06d", RANDOM.nextInt(1_000_000));
        boolean devTestingBypass = !properties.notifications().mailEnabled()
            && devFixedOtp != null
            && devFixedOtp.matches("\\d{6}");
        long effectiveCooldown = devTestingBypass ? 0L : properties.security().otpCooldownSeconds();
        String codeHash = HmacUtil.sha256Hex(normalizedEmail + ":" + code);

        if (redis != null) {
            try {
                if (effectiveCooldown > 0 && Boolean.TRUE.equals(redis.hasKey(cooldownKey))) {
                    throw AppException.tooManyRequests("Please wait a moment before requesting another verification code.");
                }
                redis.opsForValue().set(otpKey, codeHash, Duration.ofSeconds(properties.security().otpTtlSeconds()));
                if (effectiveCooldown > 0) {
                    redis.opsForValue().set(cooldownKey, "1", Duration.ofSeconds(effectiveCooldown));
                }
                redis.opsForValue().set(attemptsKey, "0", Duration.ofSeconds(properties.security().otpTtlSeconds()));
                return code;
            } catch (AppException ex) {
                throw ex;
            } catch (Exception ignored) {
                // Local fallback when Redis offline
            }
        }

        Instant now = Instant.now();
        LocalOtp existing = localStore.get(normalizedEmail);
        if (effectiveCooldown > 0 && existing != null && existing.cooldownUntil().isAfter(now)) {
            throw AppException.tooManyRequests("Please wait a moment before requesting another verification code.");
        }
        localStore.put(normalizedEmail, new LocalOtp(
            codeHash,
            0,
            now.plusSeconds(properties.security().otpTtlSeconds()),
            now.plusSeconds(effectiveCooldown)
        ));
        return code;
    }

    public void verifyAndConsumeOtp(String normalizedEmail, String rawCode) {
        String expectedHash = HmacUtil.sha256Hex(normalizedEmail + ":" + rawCode);
        String otpKey = "otp:code:" + normalizedEmail;
        String attemptsKey = "otp:attempts:" + normalizedEmail;

        if (redis != null) {
            try {
                String storedHash = redis.opsForValue().get(otpKey);
                if (storedHash == null) {
                    throw AppException.unauthorized("OTP_EXPIRED", "Verification code is invalid or expired.");
                }
                Long attempts = redis.opsForValue().increment(attemptsKey);
                if (attempts != null && attempts > properties.security().otpMaxAttempts()) {
                    redis.delete(otpKey);
                    throw AppException.unauthorized("OTP_MAX_ATTEMPTS", "Maximum OTP attempts exceeded. Request a new code.");
                }
                if (!storedHash.equals(expectedHash)) {
                    throw AppException.unauthorized("OTP_INVALID", "Incorrect verification code.");
                }
                // Single-use: consume immediately
                redis.delete(otpKey);
                redis.delete(attemptsKey);
                return;
            } catch (AppException ex) {
                throw ex;
            } catch (Exception ignored) {
                // Local fallback
            }
        }

        LocalOtp entry = localStore.get(normalizedEmail);
        if (entry == null || entry.expiresAt().isBefore(Instant.now())) {
            localStore.remove(normalizedEmail);
            throw AppException.unauthorized("OTP_EXPIRED", "Verification code is invalid or expired.");
        }
        int nextAttempts = entry.attempts() + 1;
        if (nextAttempts > properties.security().otpMaxAttempts()) {
            localStore.remove(normalizedEmail);
            throw AppException.unauthorized("OTP_MAX_ATTEMPTS", "Maximum OTP attempts exceeded. Request a new code.");
        }
        if (!entry.hash().equals(expectedHash)) {
            localStore.put(normalizedEmail, new LocalOtp(entry.hash(), nextAttempts, entry.expiresAt(), entry.cooldownUntil()));
            throw AppException.unauthorized("OTP_INVALID", "Incorrect verification code.");
        }
        localStore.remove(normalizedEmail);
    }
}
