package com.kqm.publishing.module.devices;

import com.kqm.publishing.common.config.AppProperties;
import com.kqm.publishing.common.security.JwtService;
import com.kqm.publishing.infrastructure.persistence.mongo.document.DeviceRegistrationDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.DeviceReplacementRequestDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.DeviceRegistrationMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.DeviceReplacementRequestMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.UserMongoRepository;
import com.kqm.publishing.module.audit.service.AuditService;
import com.kqm.publishing.module.auth.service.RefreshTokenStoreService;
import com.kqm.publishing.module.devices.service.DeviceService;
import com.kqm.publishing.module.notifications.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DeviceRestrictionAndContentAccessTest {
    private DeviceRegistrationMongoRepository deviceRepo;
    private DeviceReplacementRequestMongoRepository replacementRepo;
    private RefreshTokenStoreService refreshStore;
    private DeviceService deviceService;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setup() {
        deviceRepo = mock(DeviceRegistrationMongoRepository.class);
        replacementRepo = mock(DeviceReplacementRequestMongoRepository.class);
        AppProperties props = new AppProperties(
            new AppProperties.Brand("KNOWLEDGE OF QUANTUM MEDICINE", "pathologyprasunna.com", "JSS", "support@pathologyprasunna.com"),
            new AppProperties.Cors(List.of("http://localhost:3000")),
            new AppProperties.Security("0123456789abcdef0123456789abcdef0123456789abcdef", 900, 3600, 600, 60, 5, true),
            new AppProperties.Razorpay("k", "s", "w"),
            new AppProperties.Storage("minio", "http://localhost:9000", "ap-south-1", "", "", "pub", "priv", 300),
            new AppProperties.Notifications(false, "noreply@pathologyprasunna.com", false, false)
        );
        refreshStore = spy(new RefreshTokenStoreService(mock(ObjectProvider.class), props));
        deviceService = new DeviceService(
            deviceRepo, replacementRepo, mock(UserMongoRepository.class),
            refreshStore, new JwtService(props), mock(NotificationService.class), mock(AuditService.class)
        );
    }

    @Test
    void detectsConflictWhenSecondDeviceOrReinstallAttemptsActivation() {
        DeviceRegistrationDoc existing = new DeviceRegistrationDoc();
        existing.setId("dev-old");
        existing.setUserId("user-1");
        existing.setInstallationIdHash("different-hash");
        existing.setDeviceModel("Pixel 8");
        existing.setStatus("ACTIVE");
        existing.setLastSeenAt(Instant.now());

        when(deviceRepo.findByUserIdAndStatus("user-1", "ACTIVE")).thenReturn(Optional.of(existing));

        var res = deviceService.registerOrVerifyDevice(
            "user-1", "reader@example.com", "new-install-secret",
            "IOS", "iPhone 16", "18.1", "1.0.0", "VERIFIED", null, "127.0.0.1"
        );

        assertFalse(res.activated());
        assertTrue(res.conflictDetected());
        assertEquals("Pixel 8", res.existingDeviceModel());
    }

    @Test
    void approvingReplacementRevokesOldDeviceAndTokensAndActivatesNewDevice() {
        DeviceRegistrationDoc oldDevice = new DeviceRegistrationDoc();
        oldDevice.setId("dev-old");
        oldDevice.setUserId("user-1");
        oldDevice.setStatus("ACTIVE");
        oldDevice.setRefreshTokenFamilyId("fam-old");

        DeviceRegistrationDoc newDevice = new DeviceRegistrationDoc();
        newDevice.setId("dev-new");
        newDevice.setUserId("user-1");
        newDevice.setStatus("PENDING_APPROVAL");

        DeviceReplacementRequestDoc req = new DeviceReplacementRequestDoc();
        req.setId("req-1");
        req.setUserId("user-1");
        req.setExistingDeviceId("dev-old");
        req.setRequestedDeviceId("dev-new");
        req.setRequestedDeviceModel("iPhone 16");
        req.setStatus("PENDING");

        when(replacementRepo.findById("req-1")).thenReturn(Optional.of(req));
        when(deviceRepo.findByUserIdAndStatus("user-1", "ACTIVE")).thenReturn(Optional.of(oldDevice));
        when(deviceRepo.findById("dev-new")).thenReturn(Optional.of(newDevice));

        var reviewed = deviceService.reviewReplacementRequest("req-1", "admin-1", "APPROVED", "Verified phone loss", "10.0.0.1");

        assertEquals("APPROVED", reviewed.getStatus());
        assertEquals("REVOKED", oldDevice.getStatus());
        assertEquals("ACTIVE", newDevice.getStatus());
        verify(refreshStore, times(1)).revokeFamily("fam-old");
        verify(deviceRepo, atLeast(2)).save(any(DeviceRegistrationDoc.class));
    }

    @Test
    void allowsGooglePlayReviewerAccountAcrossMultipleReviewDevicesSimultaneouslyWithoutRevokingOthers() {
        DeviceRegistrationDoc phone1 = new DeviceRegistrationDoc();
        phone1.setId("dev-review-1");
        phone1.setUserId("user-review");
        phone1.setInstallationIdHash("old-review-hash");
        phone1.setDeviceModel("Pixel 7 Emulator");
        phone1.setStatus("ACTIVE");
        phone1.setRefreshTokenFamilyId("fam-r1");
        phone1.setLastSeenAt(Instant.now());

        when(deviceRepo.findByUserIdAndInstallationIdHash(eq("user-review"), any())).thenReturn(Optional.empty());
        when(deviceRepo.findAllByUserIdAndStatusOrderByLastSeenAtDesc("user-review", "ACTIVE"))
            .thenAnswer(inv -> List.of(phone1));
        List<DeviceRegistrationDoc> saved = new java.util.ArrayList<>();
        when(deviceRepo.save(any(DeviceRegistrationDoc.class))).thenAnswer(inv -> {
            DeviceRegistrationDoc d = inv.getArgument(0);
            saved.add(d);
            return d;
        });

        var res = deviceService.registerOrVerifyDevice(
            "user-review", "reviewer@pathologyprasuna.com", "second-review-secret",
            "ANDROID", "Pixel Tablet Emulator", "15", "1.0.1", "VERIFIED", null, "127.0.0.1"
        );

        assertTrue(res.activated());
        assertFalse(res.conflictDetected());
        assertEquals("ACTIVE", phone1.getStatus());
        assertFalse(saved.isEmpty());
        assertEquals("ACTIVE_SHARED", saved.get(0).getStatus());
        verify(refreshStore, never()).revokeFamily("fam-r1");
        when(deviceRepo.findByUserIdOrderByCreatedAtDesc("user-review")).thenReturn(List.of(phone1, saved.get(0)));
        assertTrue(deviceService.isDeviceActiveForUser("user-review", "dev-review-1"));
        assertTrue(deviceService.isDeviceActiveForUser("user-review", saved.get(0).getId()));
        saved.get(0).setStatus("REVOKED");
        assertFalse(deviceService.isDeviceActiveForUser("user-review", saved.get(0).getId()));
    }
}
