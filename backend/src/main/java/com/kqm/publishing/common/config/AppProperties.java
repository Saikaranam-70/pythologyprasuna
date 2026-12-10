package com.kqm.publishing.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
    Brand brand,
    Cors cors,
    Security security,
    Razorpay razorpay,
    Storage storage,
    Notifications notifications
) {
    public record Brand(String name, String domain, String mobileAppName, String supportEmail) {}
    public record Cors(List<String> allowedOrigins) {}
    public record Security(
        String jwtSecret,
        long accessTokenTtlSeconds,
        long refreshTokenTtlSeconds,
        long otpTtlSeconds,
        long otpCooldownSeconds,
        int otpMaxAttempts,
        boolean adminMfaRequired
    ) {}
    public record Razorpay(String keyId, String keySecret, String webhookSecret) {}
    public record Storage(
        String provider,
        String endpoint,
        String region,
        String accessKey,
        String secretKey,
        String publicBucket,
        String privateBucket,
        long presignTtlSeconds
    ) {}
    public record Notifications(
        boolean mailEnabled,
        String fromAddress,
        boolean fcmEnabled,
        boolean apnsEnabled
    ) {}
}
