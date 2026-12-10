package com.kqm.publishing.infrastructure.persistence.mongo.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;

@Document(collection = "device_registrations")
public class DeviceRegistrationDoc {
    @Id
    private String id = UUID.randomUUID().toString();
    @Indexed
    private String userId;
    @Indexed
    private String installationIdHash;
    private String platform; // ANDROID, IOS
    private String deviceModel;
    private String osVersion;
    private String appVersion;
    private String attestationStatus = "UNVERIFIED";
    private String pushToken;
    private String status = "ACTIVE"; // ACTIVE, PENDING_APPROVAL, REVOKED, REJECTED
    private String refreshTokenFamilyId;
    private Instant activatedAt;
    private Instant revokedAt;
    private String revokedReason;
    private Instant lastSeenAt = Instant.now();
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getInstallationIdHash() { return installationIdHash; }
    public void setInstallationIdHash(String installationIdHash) { this.installationIdHash = installationIdHash; }
    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }
    public String getDeviceModel() { return deviceModel; }
    public void setDeviceModel(String deviceModel) { this.deviceModel = deviceModel; }
    public String getOsVersion() { return osVersion; }
    public void setOsVersion(String osVersion) { this.osVersion = osVersion; }
    public String getAppVersion() { return appVersion; }
    public void setAppVersion(String appVersion) { this.appVersion = appVersion; }
    public String getAttestationStatus() { return attestationStatus; }
    public void setAttestationStatus(String attestationStatus) { this.attestationStatus = attestationStatus; }
    public String getPushToken() { return pushToken; }
    public void setPushToken(String pushToken) { this.pushToken = pushToken; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getRefreshTokenFamilyId() { return refreshTokenFamilyId; }
    public void setRefreshTokenFamilyId(String refreshTokenFamilyId) { this.refreshTokenFamilyId = refreshTokenFamilyId; }
    public Instant getActivatedAt() { return activatedAt; }
    public void setActivatedAt(Instant activatedAt) { this.activatedAt = activatedAt; }
    public Instant getRevokedAt() { return revokedAt; }
    public void setRevokedAt(Instant revokedAt) { this.revokedAt = revokedAt; }
    public String getRevokedReason() { return revokedReason; }
    public void setRevokedReason(String revokedReason) { this.revokedReason = revokedReason; }
    public Instant getLastSeenAt() { return lastSeenAt; }
    public void setLastSeenAt(Instant lastSeenAt) { this.lastSeenAt = lastSeenAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
