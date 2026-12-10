package com.kqm.publishing.module.content.adapter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kqm.publishing.common.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class CloudinaryImageService {
    private static final Logger log = LoggerFactory.getLogger(CloudinaryImageService.class);

    private final AppProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(15))
        .build();

    public CloudinaryImageService(AppProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public boolean isConfigured() {
        AppProperties.Cloudinary cfg = properties.cloudinary();
        return cfg != null
            && cfg.cloudName() != null && !cfg.cloudName().isBlank()
            && cfg.apiKey() != null && !cfg.apiKey().isBlank()
            && cfg.apiSecret() != null && !cfg.apiSecret().isBlank();
    }

    public String uploadImage(
        byte[] imageBytes,
        String fileName,
        String contentType,
        String subFolder,
        String publicIdOptional
    ) throws Exception {
        if (!isConfigured()) {
            throw new IllegalStateException("Cloudinary credentials are not configured.");
        }
        AppProperties.Cloudinary cfg = properties.cloudinary();
        String baseFolder = (cfg.folder() == null || cfg.folder().isBlank()) ? "kqm-publishing" : cfg.folder().trim();
        String fullFolder = (subFolder == null || subFolder.isBlank()) ? baseFolder : baseFolder + "/" + subFolder.trim();
        String timestamp = String.valueOf(Instant.now().getEpochSecond());

        TreeMap<String, String> signedParams = new TreeMap<>();
        signedParams.put("folder", fullFolder);
        if (publicIdOptional != null && !publicIdOptional.isBlank()) {
            signedParams.put("overwrite", "true");
            signedParams.put("public_id", publicIdOptional.trim());
        }
        signedParams.put("timestamp", timestamp);

        StringBuilder toSign = new StringBuilder();
        for (Map.Entry<String, String> entry : signedParams.entrySet()) {
            if (!toSign.isEmpty()) toSign.append('&');
            toSign.append(entry.getKey()).append('=').append(entry.getValue());
        }
        toSign.append(cfg.apiSecret().trim());
        String signature = sha1Hex(toSign.toString());

        String boundary = "----KqmCloudinary" + UUID.randomUUID().toString().replace("-", "");
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        writeFormField(body, boundary, "api_key", cfg.apiKey().trim());
        writeFormField(body, boundary, "timestamp", timestamp);
        writeFormField(body, boundary, "folder", fullFolder);
        if (publicIdOptional != null && !publicIdOptional.isBlank()) {
            writeFormField(body, boundary, "overwrite", "true");
            writeFormField(body, boundary, "public_id", publicIdOptional.trim());
        }
        writeFormField(body, boundary, "signature", signature);
        writeFilePart(
            body,
            boundary,
            "file",
            (fileName == null || fileName.isBlank()) ? "image.png" : fileName,
            (contentType == null || contentType.isBlank()) ? "image/png" : contentType,
            imageBytes
        );
        body.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

        URI uri = URI.create("https://api.cloudinary.com/v1_1/" + cfg.cloudName().trim() + "/image/upload");
        HttpRequest req = HttpRequest.newBuilder(uri)
            .timeout(Duration.ofSeconds(30))
            .header("Content-Type", "multipart/form-data; boundary=" + boundary)
            .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
            .build();

        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
            log.warn("Cloudinary upload failed ({}): {}", resp.statusCode(), resp.body());
            throw new IllegalStateException("Cloudinary upload rejected (" + resp.statusCode() + "): " + resp.body());
        }
        JsonNode json = objectMapper.readTree(resp.body());
        String secureUrl = json.path("secure_url").asText("");
        if (secureUrl.isBlank()) {
            throw new IllegalStateException("Cloudinary response missing secure_url.");
        }
        return secureUrl;
    }

    private static void writeFormField(ByteArrayOutputStream out, String boundary, String name, String value) throws Exception {
        String part = "--" + boundary + "\r\n"
            + "Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n"
            + value + "\r\n";
        out.write(part.getBytes(StandardCharsets.UTF_8));
    }

    private static void writeFilePart(
        ByteArrayOutputStream out,
        String boundary,
        String fieldName,
        String fileName,
        String contentType,
        byte[] bytes
    ) throws Exception {
        String header = "--" + boundary + "\r\n"
            + "Content-Disposition: form-data; name=\"" + fieldName + "\"; filename=\"" + fileName + "\"\r\n"
            + "Content-Type: " + contentType + "\r\n\r\n";
        out.write(header.getBytes(StandardCharsets.UTF_8));
        out.write(bytes);
        out.write("\r\n".getBytes(StandardCharsets.UTF_8));
    }

    private static String sha1Hex(String input) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : digest) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
