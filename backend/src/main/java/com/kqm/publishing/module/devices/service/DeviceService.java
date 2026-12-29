package com.kqm.publishing.module.devices.service;

import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.common.security.HmacUtil;
import com.kqm.publishing.common.security.JwtService;
import com.kqm.publishing.infrastructure.persistence.mongo.document.DeviceRegistrationDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.DeviceReplacementRequestDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.UserDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.DeviceRegistrationMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.DeviceReplacementRequestMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.UserMongoRepository;
import com.kqm.publishing.module.audit.service.AuditService;
import com.kqm.publishing.module.auth.service.RefreshTokenStoreService;
import com.kqm.publishing.module.notifications.service.NotificationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class DeviceService {
    private final DeviceRegistrationMongoRepository deviceRepo;
    private final DeviceReplacementRequestMongoRepository replacementRepo;
    private final UserMongoRepository userRepo;
    private final RefreshTokenStoreService refreshStore;
    private final JwtService jwtService;
    private final NotificationService notificationService;
    private final AuditService auditService;

    @Value("${app.play-review.enabled:true}")
    private boolean playReviewEnabled = true;

    @Value("${app.play-review.email:reviewer@pathologyprasuna.com,playreview@pathologyprasuna.com}")
    private String playReviewEmail = "reviewer@pathologyprasuna.com,playreview@pathologyprasuna.com";

    public record RegisterDeviceResult(
        boolean activated,
        boolean conflictDetected,
        String deviceId,
        String deviceAccessToken,
        String deviceRefreshToken,
        String existingDeviceModel,
        Instant existingDeviceLastSeenAt
    ) {}

    public DeviceService(
        DeviceRegistrationMongoRepository deviceRepo,
        DeviceReplacementRequestMongoRepository replacementRepo,
        UserMongoRepository userRepo,
        RefreshTokenStoreService refreshStore,
        JwtService jwtService,
        NotificationService notificationService,
        AuditService auditService
    ) {
        this.deviceRepo = deviceRepo;
        this.replacementRepo = replacementRepo;
        this.userRepo = userRepo;
        this.refreshStore = refreshStore;
        this.jwtService = jwtService;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    public RegisterDeviceResult registerOrVerifyDevice(
        String userId,
        String userEmail,
        String installationSecret,
        String platform,
        String deviceModel,
        String osVersion,
        String appVersion,
        String attestationStatus,
        String pushToken,
        String clientIp
    ) {
        String installHash = HmacUtil.sha256Hex(userId + ":" + installationSecret);

        if (isPlayReviewerAccount(userEmail)) {
            var existingForThisMobile = deviceRepo.findByUserIdAndInstallationIdHash(userId, installHash);
            boolean hasPrimaryActive = findPrimaryActiveDevice(userId).isPresent();
            if (existingForThisMobile.isPresent()) {
                DeviceRegistrationDoc device = existingForThisMobile.get();
                if (!"ACTIVE".equals(device.getStatus()) && !"ACTIVE_SHARED".equals(device.getStatus())) {
                    device.setStatus(hasPrimaryActive ? "ACTIVE_SHARED" : "ACTIVE");
                }
                device.setPlatform(platform);
                device.setDeviceModel(deviceModel);
                device.setOsVersion(osVersion);
                device.setAppVersion(appVersion);
                if (device.getRefreshTokenFamilyId() == null || device.getRefreshTokenFamilyId().isBlank()) {
                    device.setRefreshTokenFamilyId(UUID.randomUUID().toString());
                }
                if (pushToken != null && !pushToken.isBlank()) device.setPushToken(pushToken);
                device.setLastSeenAt(Instant.now());
                device.setUpdatedAt(Instant.now());
                deviceRepo.save(device);

                String access = jwtService.issueCustomerAccessToken(userId, userEmail, device.getId());
                String refresh = refreshStore.issueRefreshToken(
                    userId, userEmail, "CUSTOMER", device.getId(), device.getRefreshTokenFamilyId()
                );
                return new RegisterDeviceResult(true, false, device.getId(), access, refresh, null, null);
            }
            // Fall through cleanly without revoking any other logged-in review mobile
        } else {
            var existingActiveOpt = findPrimaryActiveDevice(userId);
            if (existingActiveOpt.isPresent()) {
                DeviceRegistrationDoc active = existingActiveOpt.get();
                if (active.getInstallationIdHash().equals(installHash)) {
                    active.setLastSeenAt(Instant.now());
                    active.setUpdatedAt(Instant.now());
                    if (pushToken != null && !pushToken.isBlank()) active.setPushToken(pushToken);
                    if (appVersion != null) active.setAppVersion(appVersion);
                    deviceRepo.save(active);

                    String access = jwtService.issueCustomerAccessToken(userId, userEmail, active.getId());
                    String refresh = refreshStore.issueRefreshToken(
                        userId, userEmail, "CUSTOMER", active.getId(), active.getRefreshTokenFamilyId()
                    );
                    return new RegisterDeviceResult(true, false, active.getId(), access, refresh, null, null);
                }

                // Different installation detected while an ACTIVE device already exists
                auditService.record("USER", userId, clientIp, "DEVICE_LIMIT_CONFLICT", "DEVICE", active.getId(),
                    "Attempted login from " + deviceModel + " (" + platform + ")");
                return new RegisterDeviceResult(
                    false, true, null, null, null, active.getDeviceModel(), active.getLastSeenAt()
                );
            }
        }

        // Activate this device immediately (use ACTIVE_SHARED when a review account already holds primary ACTIVE)
        boolean reviewerAdditionalDevice = isPlayReviewerAccount(userEmail)
            && findPrimaryActiveDevice(userId).isPresent();
        String familyId = UUID.randomUUID().toString();
        DeviceRegistrationDoc created = new DeviceRegistrationDoc();
        created.setUserId(userId);
        created.setInstallationIdHash(installHash);
        created.setPlatform(platform);
        created.setDeviceModel(deviceModel);
        created.setOsVersion(osVersion);
        created.setAppVersion(appVersion);
        created.setAttestationStatus(attestationStatus == null ? "UNVERIFIED" : attestationStatus);
        created.setPushToken(pushToken);
        created.setStatus(reviewerAdditionalDevice ? "ACTIVE_SHARED" : "ACTIVE");
        created.setRefreshTokenFamilyId(familyId);
        created.setActivatedAt(Instant.now());
        deviceRepo.save(created);

        String access = jwtService.issueCustomerAccessToken(userId, userEmail, created.getId());
        String refresh = refreshStore.issueRefreshToken(userId, userEmail, "CUSTOMER", created.getId(), familyId);
        auditService.record("USER", userId, clientIp, "DEVICE_ACTIVATED", "DEVICE", created.getId(),
            "Activated " + deviceModel + " (" + platform + ")");
        notificationService.recordInAppNotification(
            userId,
            "DEVICE_ACTIVATED",
            "Device Verified & Linked",
            "Your " + deviceModel + " is now the active reading device for your JSS account.",
            Map.of("actionRoute", "devices")
        );
        return new RegisterDeviceResult(true, false, created.getId(), access, refresh, null, null);
    }

    public DeviceReplacementRequestDoc submitReplacementRequest(
        String userId,
        String installationSecret,
        String platform,
        String deviceModel,
        String reason,
        String clientIp
    ) {
        DeviceRegistrationDoc existingActive = findPrimaryActiveDevice(userId).orElse(null);
        String requestedHash = HmacUtil.sha256Hex(userId + ":" + installationSecret);

        DeviceRegistrationDoc pendingDevice = new DeviceRegistrationDoc();
        pendingDevice.setUserId(userId);
        pendingDevice.setInstallationIdHash(requestedHash);
        pendingDevice.setPlatform(platform);
        pendingDevice.setDeviceModel(deviceModel);
        pendingDevice.setStatus("PENDING_APPROVAL");
        pendingDevice.setRefreshTokenFamilyId(UUID.randomUUID().toString());
        deviceRepo.save(pendingDevice);

        DeviceReplacementRequestDoc req = new DeviceReplacementRequestDoc();
        req.setUserId(userId);
        req.setExistingDeviceId(existingActive != null ? existingActive.getId() : null);
        req.setRequestedDeviceId(pendingDevice.getId());
        req.setRequestedInstallationIdHash(requestedHash);
        req.setRequestedPlatform(platform);
        req.setRequestedDeviceModel(deviceModel);
        req.setReason(reason);
        req.setStatus("PENDING");
        replacementRepo.save(req);

        auditService.record("USER", userId, clientIp, "DEVICE_REPLACEMENT_REQUESTED", "DEVICE_REQUEST", req.getId(), reason);
        notificationService.recordInAppNotification(
            userId,
            "DEVICE_REPLACEMENT_SUBMITTED",
            "Device Transfer Request Submitted",
            "Transfer request for " + deviceModel + " has been sent to the Knowledge of Quantum Medicine Admin team.",
            Map.of("actionRoute", "devices")
        );
        return req;
    }

    public DeviceReplacementRequestDoc reviewReplacementRequest(
        String requestId,
        String adminId,
        String decision, // APPROVED, REJECTED, INFO_REQUESTED
        String note,
        String adminIp
    ) {
        DeviceReplacementRequestDoc req = replacementRepo.findById(requestId)
            .orElseThrow(() -> AppException.notFound("REQUEST_NOT_FOUND", "Device replacement request not found."));

        if (!"PENDING".equals(req.getStatus()) && !"INFO_REQUESTED".equals(req.getStatus())) {
            throw AppException.conflict("ALREADY_REVIEWED", "This device request has already been finalized.");
        }

        if ("APPROVED".equals(decision)) {
            // 1. Revoke existing active devices & invalidate all their refresh tokens
            for (DeviceRegistrationDoc oldDevice : findActiveDevices(req.getUserId())) {
                oldDevice.setStatus("REVOKED");
                oldDevice.setRevokedAt(Instant.now());
                oldDevice.setRevokedReason("Replaced by approved request " + req.getId());
                deviceRepo.save(oldDevice);
                refreshStore.revokeFamily(oldDevice.getRefreshTokenFamilyId());
            }

            // 2. Activate requested device
            DeviceRegistrationDoc newDevice = deviceRepo.findById(req.getRequestedDeviceId())
                .orElseThrow(() -> AppException.notFound("DEVICE_NOT_FOUND", "Requested device record missing."));
            newDevice.setStatus("ACTIVE");
            newDevice.setActivatedAt(Instant.now());
            newDevice.setUpdatedAt(Instant.now());
            deviceRepo.save(newDevice);

            req.setStatus("APPROVED");
            notifyUserDeviceDecision(req.getUserId(), "Device Transfer Approved",
                "Your new device (" + req.getRequestedDeviceModel() + ") is now active in JSS. Your previous device has been revoked.");
        } else if ("REJECTED".equals(decision)) {
            if (req.getRequestedDeviceId() != null) {
                deviceRepo.findById(req.getRequestedDeviceId()).ifPresent(d -> {
                    d.setStatus("REJECTED");
                    deviceRepo.save(d);
                });
            }
            req.setStatus("REJECTED");
            notifyUserDeviceDecision(req.getUserId(), "Device Transfer Update",
                "Your device replacement request was not approved. Reason: " + (note == null ? "Verification required." : note));
        } else if ("INFO_REQUESTED".equals(decision)) {
            req.setStatus("INFO_REQUESTED");
            req.setVerificationCodeRequired(true);
            notifyUserDeviceDecision(req.getUserId(), "Additional Device Verification Needed",
                "Please reply to support with verification details: " + (note == null ? "" : note));
        } else {
            throw AppException.badRequest("INVALID_DECISION", "Decision must be APPROVED, REJECTED, or INFO_REQUESTED.");
        }

        req.setReviewedByAdminId(adminId);
        req.setReviewNote(note);
        req.setReviewedAt(Instant.now());
        req.setUpdatedAt(Instant.now());
        replacementRepo.save(req);

        auditService.record("ADMIN", adminId, adminIp, "DEVICE_REPLACEMENT_" + decision, "DEVICE_REQUEST", req.getId(), note);
        return req;
    }

    public boolean isDeviceActiveForUser(String userId, String deviceId) {
        if (deviceId == null || deviceId.isBlank()) return false;
        boolean matchesActive = findActiveDevices(userId).stream()
            .anyMatch(d -> d.getId().equals(deviceId));
        if (matchesActive) {
            return true;
        }
        return playReviewEnabled
            && userRepo.findById(userId).map(u -> isPlayReviewerAccount(u.getEmail())).orElse(false)
            && deviceRepo.findById(deviceId)
                .map(d -> userId.equals(d.getUserId()))
                .orElse(false);
    }

    public DeviceRegistrationDoc getActiveDeviceForSession(String userId, String sessionDeviceId) {
        if (sessionDeviceId != null && !sessionDeviceId.isBlank()) {
            var exact = deviceRepo.findById(sessionDeviceId)
                .filter(d -> userId.equals(d.getUserId())
                    && ("ACTIVE".equals(d.getStatus()) || "ACTIVE_SHARED".equals(d.getStatus())));
            if (exact.isPresent()) {
                return exact.get();
            }
        }
        return findPrimaryActiveDevice(userId).orElse(null);
    }

    public boolean updatePushToken(String userId, String sessionDeviceId, String pushToken) {
        if (pushToken == null || pushToken.isBlank()) {
            return false;
        }
        DeviceRegistrationDoc target = getActiveDeviceForSession(userId, sessionDeviceId);
        if (target == null) {
            return false;
        }
        target.setPushToken(pushToken.trim());
        target.setUpdatedAt(Instant.now());
        deviceRepo.save(target);
        return true;
    }

    private List<DeviceRegistrationDoc> findActiveDevices(String userId) {
        List<DeviceRegistrationDoc> history = deviceRepo.findByUserIdOrderByCreatedAtDesc(userId);
        if (history != null && !history.isEmpty()) {
            List<DeviceRegistrationDoc> activeFromHistory = history.stream()
                .filter(d -> "ACTIVE".equals(d.getStatus()) || "ACTIVE_SHARED".equals(d.getStatus()))
                .toList();
            if (!activeFromHistory.isEmpty()) {
                return activeFromHistory;
            }
        }
        List<DeviceRegistrationDoc> list = deviceRepo.findAllByUserIdAndStatusOrderByLastSeenAtDesc(userId, "ACTIVE");
        if (list != null && !list.isEmpty()) {
            return list;
        }
        return deviceRepo.findByUserIdAndStatus(userId, "ACTIVE").map(List::of).orElse(List.of());
    }

    private Optional<DeviceRegistrationDoc> findPrimaryActiveDevice(String userId) {
        List<DeviceRegistrationDoc> list = findActiveDevices(userId);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public List<DeviceRegistrationDoc> getDeviceHistory(String userId) {
        return deviceRepo.findByUserIdOrderByCreatedAtDesc(userId);
    }

    private boolean isPlayReviewerAccount(String rawEmail) {
        if (!playReviewEnabled || rawEmail == null || playReviewEmail == null || playReviewEmail.isBlank()) {
            return false;
        }
        String target = rawEmail.trim().toLowerCase(Locale.ROOT);
        for (String candidate : playReviewEmail.split(",")) {
            if (target.equals(candidate.trim().toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private void notifyUserDeviceDecision(String userId, String subject, String message) {
        notificationService.recordInAppNotification(
            userId,
            "DEVICE_REPLACEMENT",
            subject,
            message,
            Map.of("actionRoute", "devices")
        );
        UserDoc user = userRepo.findById(userId).orElse(null);
        if (user != null) {
            notificationService.sendEmail(userId, user.getEmail(), "DEVICE_REPLACEMENT", subject, message);
        }
    }
}
