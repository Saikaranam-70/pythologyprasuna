package com.kqm.publishing.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.ConstructorBinding;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
                Brand brand,
                Cors cors,
                Security security,
                Razorpay razorpay,
                Storage storage,
                Notifications notifications,
                Cloudinary cloudinary,
                GooglePlay googlePlay) {
        @ConstructorBinding
        public AppProperties {
        }

        public AppProperties(
                        Brand brand,
                        Cors cors,
                        Security security,
                        Razorpay razorpay,
                        Storage storage,
                        Notifications notifications) {
                this(brand, cors, security, razorpay, storage, notifications, null, null);
        }

        public AppProperties(
                        Brand brand,
                        Cors cors,
                        Security security,
                        Razorpay razorpay,
                        Storage storage,
                        Notifications notifications,
                        Cloudinary cloudinary) {
                this(brand, cors, security, razorpay, storage, notifications, cloudinary, null);
        }

        public record Brand(String name, String domain, String mobileAppName, String supportEmail) {
        }

        public record Cors(List<String> allowedOrigins) {
        }

        public record Security(
                        String jwtSecret,
                        long accessTokenTtlSeconds,
                        long refreshTokenTtlSeconds,
                        long otpTtlSeconds,
                        long otpCooldownSeconds,
                        int otpMaxAttempts,
                        boolean adminMfaRequired) {
        }

        public record Razorpay(String keyId, String keySecret, String webhookSecret) {
        }

        public record Storage(
                        String provider,
                        String endpoint,
                        String region,
                        String accessKey,
                        String secretKey,
                        String publicBucket,
                        String privateBucket,
                        long presignTtlSeconds) {
        }

        public record Notifications(
                        boolean mailEnabled,
                        String fromAddress,
                        boolean fcmEnabled,
                        boolean apnsEnabled) {
        }

        public record Cloudinary(
                        String cloudName,
                        String apiKey,
                        String apiSecret,
                        String folder) {
        }

        public record GooglePlay(
                        String packageName,
                        String serviceAccountJson,
                        boolean allowTestTokens) {
        }
}
