package com.kqm.publishing.module.content.port;

import java.io.InputStream;
import java.time.Duration;

public interface ObjectStoragePort {
    void putPrivateObject(String objectKey, InputStream data, long contentLength, String contentType);
    void putPublicObject(String objectKey, InputStream data, long contentLength, String contentType);
    String generatePrivateDownloadUrl(String objectKey, Duration ttl);
    String generatePrivateUploadUrl(String objectKey, String contentType, Duration ttl);
    void deletePrivateObject(String objectKey);
    default boolean isExternalStorageConfigured() { return true; }
}
