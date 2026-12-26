package com.kqm.publishing.module.payments.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kqm.publishing.common.config.AppProperties;
import com.kqm.publishing.common.exception.AppException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

@Service
public class GooglePlayVerifierService {
    private static final Logger log = LoggerFactory.getLogger(GooglePlayVerifierService.class);
    private static final String ANDROID_PUBLISHER_SCOPE = "https://www.googleapis.com/auth/androidpublisher";

    public record PlayVerificationResult(
        boolean purchased,
        boolean pending,
        boolean acknowledged,
        String orderId,
        String message
    ) {}

    private final AppProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    private String cachedAccessToken;
    private Instant cachedTokenExpiresAt = Instant.EPOCH;

    public GooglePlayVerifierService(AppProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();
    }

    public boolean isServiceAccountConfigured() {
        var gp = properties.googlePlay();
        return gp != null && gp.serviceAccountJson() != null && !gp.serviceAccountJson().isBlank();
    }

    public String configuredPackageName() {
        var gp = properties.googlePlay();
        return (gp != null && gp.packageName() != null && !gp.packageName().isBlank())
            ? gp.packageName().trim()
            : "com.kqm.jss";
    }

    public PlayVerificationResult verifyAndAcknowledge(
        String packageName,
        String productId,
        String purchaseToken,
        String clientOrderId
    ) {
        String expectedPackage = configuredPackageName();
        String effectivePackage = (packageName == null || packageName.isBlank()) ? expectedPackage : packageName.trim();
        if (!expectedPackage.equals(effectivePackage)) {
            throw AppException.badRequest("INVALID_PACKAGE_NAME", "App package name mismatch for Google Play purchase.");
        }

        if (!isServiceAccountConfigured()) {
            var gp = properties.googlePlay();
            boolean allowTest = gp != null && gp.allowTestTokens();
            if (allowTest) {
                log.info("[GOOGLE-PLAY-TEST-VERIFY] product={} tokenPrefix={}", productId,
                    purchaseToken.substring(0, Math.min(10, purchaseToken.length())));
                return new PlayVerificationResult(
                    true,
                    false,
                    true,
                    clientOrderId != null && !clientOrderId.isBlank() ? clientOrderId : "GPA.TEST-" + System.currentTimeMillis(),
                    "Verified in Google Play sandbox mode."
                );
            }
            throw AppException.badRequest(
                "GOOGLE_PLAY_NOT_CONFIGURED",
                "Google Play Service Account credentials are not configured on the backend."
            );
        }

        try {
            String accessToken = getOAuthAccessToken();
            String encodedPackage = URLEncoder.encode(effectivePackage, StandardCharsets.UTF_8);
            String encodedProduct = URLEncoder.encode(productId, StandardCharsets.UTF_8);
            String encodedToken = URLEncoder.encode(purchaseToken, StandardCharsets.UTF_8);

            String getUrl = String.format(
                "https://androidpublisher.googleapis.com/androidpublisher/v3/applications/%s/purchases/products/%s/tokens/%s",
                encodedPackage, encodedProduct, encodedToken
            );

            HttpRequest getReq = HttpRequest.newBuilder()
                .uri(URI.create(getUrl))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Bearer " + accessToken)
                .GET()
                .build();

            HttpResponse<String> getRes = httpClient.send(getReq, HttpResponse.BodyHandlers.ofString());
            if (getRes.statusCode() == 404 || getRes.statusCode() == 410) {
                throw AppException.badRequest("INVALID_PLAY_PURCHASE", "Purchase token is invalid or expired in Google Play.");
            }
            if (getRes.statusCode() < 200 || getRes.statusCode() >= 300) {
                log.error("Google Play verify HTTP {}: {}", getRes.statusCode(), getRes.body());
                throw AppException.badRequest("PLAY_VERIFY_FAILED", "Google Play purchase verification returned status " + getRes.statusCode());
            }

            JsonNode json = objectMapper.readTree(getRes.body());
            int purchaseState = json.path("purchaseState").asInt(-1); // 0=Purchased, 1=Canceled, 2=Pending
            int ackState = json.path("acknowledgementState").asInt(0); // 0=Yet to be acknowledged, 1=Acknowledged
            String playOrderId = json.path("orderId").asText(clientOrderId != null ? clientOrderId : "");

            if (purchaseState == 2) {
                return new PlayVerificationResult(
                    false, true, false, playOrderId,
                    "Google Play payment is pending confirmation."
                );
            }
            if (purchaseState != 0) {
                throw AppException.badRequest("PLAY_PURCHASE_NOT_COMPLETED", "Google Play purchase was canceled or not completed.");
            }

            boolean acknowledged = ackState == 1;
            if (!acknowledged) {
                acknowledged = acknowledgePurchase(accessToken, encodedPackage, encodedProduct, encodedToken);
            }

            return new PlayVerificationResult(
                true, false, acknowledged, playOrderId,
                "Google Play purchase verified and unlocked."
            );
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Failed verifying Google Play purchase token: {}", ex.getMessage());
            throw AppException.badRequest("PLAY_VERIFICATION_ERROR", "Unable to verify Google Play purchase right now.");
        }
    }

    private boolean acknowledgePurchase(
        String accessToken,
        String encodedPackage,
        String encodedProduct,
        String encodedToken
    ) throws Exception {
        String ackUrl = String.format(
            "https://androidpublisher.googleapis.com/androidpublisher/v3/applications/%s/purchases/products/%s/tokens/%s:acknowledge",
            encodedPackage, encodedProduct, encodedToken
        );
        HttpRequest ackReq = HttpRequest.newBuilder()
            .uri(URI.create(ackUrl))
            .timeout(Duration.ofSeconds(15))
            .header("Authorization", "Bearer " + accessToken)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString("{\"developerPayload\":\"kqm-jss-entitlement\"}"))
            .build();
        HttpResponse<String> ackRes = httpClient.send(ackReq, HttpResponse.BodyHandlers.ofString());
        if (ackRes.statusCode() >= 200 && ackRes.statusCode() < 300) {
            return true;
        }
        log.warn("Google Play acknowledge HTTP {}: {}", ackRes.statusCode(), ackRes.body());
        return false;
    }

    private synchronized String getOAuthAccessToken() throws Exception {
        if (cachedAccessToken != null && Instant.now().isBefore(cachedTokenExpiresAt.minusSeconds(60))) {
            return cachedAccessToken;
        }

        String rawJson = resolveServiceAccountJson(properties.googlePlay().serviceAccountJson());
        JsonNode sa = objectMapper.readTree(rawJson);
        String clientEmail = sa.path("client_email").asText();
        String privateKeyPem = sa.path("private_key").asText();
        String tokenUri = sa.path("token_uri").asText("https://oauth2.googleapis.com/token");
        if (clientEmail.isBlank() || privateKeyPem.isBlank()) {
            throw new IllegalStateException("Invalid Google Play service account JSON (missing client_email or private_key).");
        }

        long nowSec = Instant.now().getEpochSecond();
        String headerJson = objectMapper.writeValueAsString(Map.of("alg", "RS256", "typ", "JWT"));
        String claimsJson = objectMapper.writeValueAsString(Map.of(
            "iss", clientEmail,
            "scope", ANDROID_PUBLISHER_SCOPE,
            "aud", tokenUri,
            "iat", nowSec,
            "exp", nowSec + 3600
        ));

        Base64.Encoder b64Url = Base64.getUrlEncoder().withoutPadding();
        String unsignedJwt = b64Url.encodeToString(headerJson.getBytes(StandardCharsets.UTF_8))
            + "." + b64Url.encodeToString(claimsJson.getBytes(StandardCharsets.UTF_8));

        String pemBody = privateKeyPem
            .replace("-----BEGIN PRIVATE KEY-----", "")
            .replace("-----END PRIVATE KEY-----", "")
            .replace("\\n", "")
            .replaceAll("\\s+", "");
        byte[] pkcs8 = Base64.getDecoder().decode(pemBody);
        PrivateKey privateKey = KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(pkcs8));

        Signature signer = Signature.getInstance("SHA256withRSA");
        signer.initSign(privateKey);
        signer.update(unsignedJwt.getBytes(StandardCharsets.UTF_8));
        String assertion = unsignedJwt + "." + b64Url.encodeToString(signer.sign());

        String form = "grant_type=" + URLEncoder.encode("urn:ietf:params:oauth:grant-type:jwt-bearer", StandardCharsets.UTF_8)
            + "&assertion=" + URLEncoder.encode(assertion, StandardCharsets.UTF_8);

        HttpRequest tokenReq = HttpRequest.newBuilder()
            .uri(URI.create(tokenUri))
            .timeout(Duration.ofSeconds(15))
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(form))
            .build();
        HttpResponse<String> tokenRes = httpClient.send(tokenReq, HttpResponse.BodyHandlers.ofString());
        if (tokenRes.statusCode() < 200 || tokenRes.statusCode() >= 300) {
            throw new IllegalStateException("Google OAuth token exchange failed (" + tokenRes.statusCode() + ")");
        }

        JsonNode tok = objectMapper.readTree(tokenRes.body());
        cachedAccessToken = tok.path("access_token").asText();
        long expiresIn = tok.path("expires_in").asLong(3500);
        cachedTokenExpiresAt = Instant.now().plusSeconds(expiresIn);
        return cachedAccessToken;
    }

    private String resolveServiceAccountJson(String configured) throws Exception {
        String trimmed = configured.trim();
        if (trimmed.startsWith("{")) {
            return trimmed;
        }
        Path p = Path.of(trimmed);
        if (Files.exists(p)) {
            return Files.readString(p, StandardCharsets.UTF_8);
        }
        // Try base64-decoded JSON
        return new String(Base64.getDecoder().decode(trimmed), StandardCharsets.UTF_8);
    }
}
