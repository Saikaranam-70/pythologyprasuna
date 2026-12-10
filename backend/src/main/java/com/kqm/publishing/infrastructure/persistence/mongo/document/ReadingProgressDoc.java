package com.kqm.publishing.infrastructure.persistence.mongo.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;

@Document(collection = "reading_progress")
@CompoundIndex(name = "uq_user_book_progress", def = "{'userId': 1, 'bookId': 1}", unique = true)
public class ReadingProgressDoc {
    @Id
    private String id = UUID.randomUUID().toString();
    private String userId;
    private String bookId;
    private String contentVersionId;
    private String currentLocation;
    private int currentPage;
    private int totalPages;
    private double percentComplete;
    private long totalReadingSeconds;
    private String lastDeviceId;
    private Instant lastReadAt = Instant.now();
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getBookId() { return bookId; }
    public void setBookId(String bookId) { this.bookId = bookId; }
    public String getContentVersionId() { return contentVersionId; }
    public void setContentVersionId(String contentVersionId) { this.contentVersionId = contentVersionId; }
    public String getCurrentLocation() { return currentLocation; }
    public void setCurrentLocation(String currentLocation) { this.currentLocation = currentLocation; }
    public int getCurrentPage() { return currentPage; }
    public void setCurrentPage(int currentPage) { this.currentPage = currentPage; }
    public int getTotalPages() { return totalPages; }
    public void setTotalPages(int totalPages) { this.totalPages = totalPages; }
    public double getPercentComplete() { return percentComplete; }
    public void setPercentComplete(double percentComplete) { this.percentComplete = percentComplete; }
    public long getTotalReadingSeconds() { return totalReadingSeconds; }
    public void setTotalReadingSeconds(long totalReadingSeconds) { this.totalReadingSeconds = totalReadingSeconds; }
    public String getLastDeviceId() { return lastDeviceId; }
    public void setLastDeviceId(String lastDeviceId) { this.lastDeviceId = lastDeviceId; }
    public Instant getLastReadAt() { return lastReadAt; }
    public void setLastReadAt(Instant lastReadAt) { this.lastReadAt = lastReadAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
