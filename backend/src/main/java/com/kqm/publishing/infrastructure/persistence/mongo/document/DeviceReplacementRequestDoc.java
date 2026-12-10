package com.kqm.publishing.infrastructure.persistence.mongo.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;

@Document(collection = "device_replacement_requests")
public class DeviceReplacementRequestDoc {
    @Id
    private String id = UUID.randomUUID().toString();
    @Indexed
    private String userId;
    private String existingDeviceId;
    private String requestedDeviceId;
    private String requestedInstallationIdHash;
    private String requestedPlatform;
    private String requestedDeviceModel;
    private String reason;
    private boolean verificationCodeRequired;
    @Indexed
    private String status = "PENDING"; // PENDING, INFO_REQUESTED, APPROVED, REJECTED, CANCELLED
    private String reviewedByAdminId;
    private String reviewNote;
    private Instant reviewedAt;
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getExistingDeviceId() { return existingDeviceId; }
    public void setExistingDeviceId(String existingDeviceId) { this.existingDeviceId = existingDeviceId; }
    public String getRequestedDeviceId() { return requestedDeviceId; }
    public void setRequestedDeviceId(String requestedDeviceId) { this.requestedDeviceId = requestedDeviceId; }
    public String getRequestedInstallationIdHash() { return requestedInstallationIdHash; }
    public void setRequestedInstallationIdHash(String requestedInstallationIdHash) { this.requestedInstallationIdHash = requestedInstallationIdHash; }
    public String getRequestedPlatform() { return requestedPlatform; }
    public void setRequestedPlatform(String requestedPlatform) { this.requestedPlatform = requestedPlatform; }
    public String getRequestedDeviceModel() { return requestedDeviceModel; }
    public void setRequestedDeviceModel(String requestedDeviceModel) { this.requestedDeviceModel = requestedDeviceModel; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public boolean isVerificationCodeRequired() { return verificationCodeRequired; }
    public void setVerificationCodeRequired(boolean verificationCodeRequired) { this.verificationCodeRequired = verificationCodeRequired; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getReviewedByAdminId() { return reviewedByAdminId; }
    public void setReviewedByAdminId(String reviewedByAdminId) { this.reviewedByAdminId = reviewedByAdminId; }
    public String getReviewNote() { return reviewNote; }
    public void setReviewNote(String reviewNote) { this.reviewNote = reviewNote; }
    public Instant getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(Instant reviewedAt) { this.reviewedAt = reviewedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
