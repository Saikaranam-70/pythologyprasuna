package com.kqm.publishing.module.content.infrastructure;

import com.kqm.publishing.common.config.AppProperties;
import com.kqm.publishing.module.content.port.ObjectStoragePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.io.InputStream;
import java.net.URI;
import java.time.Duration;

@Component
public class S3ObjectStorageAdapter implements ObjectStoragePort {
    private static final Logger log = LoggerFactory.getLogger(S3ObjectStorageAdapter.class);
    private final AppProperties properties;

    public S3ObjectStorageAdapter(AppProperties properties) {
        this.properties = properties;
    }

    private boolean isConfigured() {
        var s = properties.storage();
        return s.accessKey() != null && !s.accessKey().isBlank()
            && s.secretKey() != null && !s.secretKey().isBlank();
    }

    @Override
    public boolean isExternalStorageConfigured() {
        return isConfigured();
    }

    private S3Client buildClient() {
        var s = properties.storage();
        return S3Client.builder()
            .endpointOverride(URI.create(s.endpoint()))
            .region(Region.of(s.region()))
            .credentialsProvider(StaticCredentialsProvider.create(
                AwsBasicCredentials.create(s.accessKey(), s.secretKey())))
            .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
            .build();
    }

    private S3Presigner buildPresigner() {
        var s = properties.storage();
        return S3Presigner.builder()
            .endpointOverride(URI.create(s.endpoint()))
            .region(Region.of(s.region()))
            .credentialsProvider(StaticCredentialsProvider.create(
                AwsBasicCredentials.create(s.accessKey(), s.secretKey())))
            .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
            .build();
    }

    @Override
    public void putPrivateObject(String objectKey, InputStream data, long contentLength, String contentType) {
        if (!isConfigured()) {
            log.warn("Object storage credentials not configured; skipped private upload for key {}", objectKey);
            return;
        }
        try (S3Client client = buildClient()) {
            client.putObject(PutObjectRequest.builder()
                .bucket(properties.storage().privateBucket())
                .key(objectKey)
                .contentType(contentType)
                .build(), RequestBody.fromInputStream(data, contentLength));
        }
    }

    @Override
    public void putPublicObject(String objectKey, InputStream data, long contentLength, String contentType) {
        if (!isConfigured()) {
            log.warn("Object storage credentials not configured; skipped public upload for key {}", objectKey);
            return;
        }
        try (S3Client client = buildClient()) {
            client.putObject(PutObjectRequest.builder()
                .bucket(properties.storage().publicBucket())
                .key(objectKey)
                .contentType(contentType)
                .build(), RequestBody.fromInputStream(data, contentLength));
        }
    }

    @Override
    public String generatePrivateDownloadUrl(String objectKey, Duration ttl) {
        if (!isConfigured()) {
            return properties.storage().endpoint() + "/private-signed-unavailable/" + objectKey;
        }
        try (S3Presigner presigner = buildPresigner()) {
            var getReq = GetObjectRequest.builder()
                .bucket(properties.storage().privateBucket())
                .key(objectKey)
                .build();
            var presignReq = GetObjectPresignRequest.builder()
                .signatureDuration(ttl)
                .getObjectRequest(getReq)
                .build();
            return presigner.presignGetObject(presignReq).url().toString();
        }
    }

    @Override
    public String generatePrivateUploadUrl(String objectKey, String contentType, Duration ttl) {
        if (!isConfigured()) {
            return properties.storage().endpoint() + "/private-upload-unavailable/" + objectKey;
        }
        try (S3Presigner presigner = buildPresigner()) {
            var putReq = PutObjectRequest.builder()
                .bucket(properties.storage().privateBucket())
                .key(objectKey)
                .contentType(contentType)
                .build();
            var presignReq = PutObjectPresignRequest.builder()
                .signatureDuration(ttl)
                .putObjectRequest(putReq)
                .build();
            return presigner.presignPutObject(presignReq).url().toString();
        }
    }

    @Override
    public void deletePrivateObject(String objectKey) {
        if (!isConfigured()) return;
        try (S3Client client = buildClient()) {
            client.deleteObject(DeleteObjectRequest.builder()
                .bucket(properties.storage().privateBucket())
                .key(objectKey)
                .build());
        }
    }
}
