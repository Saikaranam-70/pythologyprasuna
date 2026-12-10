package com.kqm.publishing.infrastructure.persistence.mongo.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;

@Document(collection = "book_content_versions")
public class BookContentVersionDoc {
    @Id
    private String id = UUID.randomUUID().toString();
    @Indexed
    private String bookId;
    private int versionNumber;
    private String format; // EPUB, PDF
    private String storageProvider;
    private String privateBucket;
    private String objectKey;
    private long sizeBytes;
    private String sha256;
    private Integer pageCount;
    private String tocJson;
    private String malwareScanStatus = "CLEAN";
    private String uploadedByAdminId;
    private boolean active;
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getBookId() { return bookId; }
    public void setBookId(String bookId) { this.bookId = bookId; }
    public int getVersionNumber() { return versionNumber; }
    public void setVersionNumber(int versionNumber) { this.versionNumber = versionNumber; }
    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }
    public String getStorageProvider() { return storageProvider; }
    public void setStorageProvider(String storageProvider) { this.storageProvider = storageProvider; }
    public String getPrivateBucket() { return privateBucket; }
    public void setPrivateBucket(String privateBucket) { this.privateBucket = privateBucket; }
    public String getObjectKey() { return objectKey; }
    public void setObjectKey(String objectKey) { this.objectKey = objectKey; }
    public long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(long sizeBytes) { this.sizeBytes = sizeBytes; }
    public String getSha256() { return sha256; }
    public void setSha256(String sha256) { this.sha256 = sha256; }
    public Integer getPageCount() { return pageCount; }
    public void setPageCount(Integer pageCount) { this.pageCount = pageCount; }
    public String getTocJson() { return tocJson; }
    public void setTocJson(String tocJson) { this.tocJson = tocJson; }
    public String getMalwareScanStatus() { return malwareScanStatus; }
    public void setMalwareScanStatus(String malwareScanStatus) { this.malwareScanStatus = malwareScanStatus; }
    public String getUploadedByAdminId() { return uploadedByAdminId; }
    public void setUploadedByAdminId(String uploadedByAdminId) { this.uploadedByAdminId = uploadedByAdminId; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
