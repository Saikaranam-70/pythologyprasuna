package com.kqm.publishing.module.devices.controller;

import com.kqm.publishing.common.api.ApiResponse;
import com.kqm.publishing.common.security.AuthenticatedPrincipal;
import com.kqm.publishing.infrastructure.persistence.mongo.document.DeviceRegistrationDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.DeviceReplacementRequestDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.DeviceRegistrationMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.DeviceReplacementRequestMongoRepository;
import com.kqm.publishing.module.devices.service.DeviceService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/devices")
public class DeviceController {
    private final DeviceService deviceService;
    private final DeviceRegistrationMongoRepository deviceRepo;
    private final DeviceReplacementRequestMongoRepository replacementRepo;

    public DeviceController(
        DeviceService deviceService,
        DeviceRegistrationMongoRepository deviceRepo,
        DeviceReplacementRequestMongoRepository replacementRepo
    ) {
        this.deviceService = deviceService;
        this.deviceRepo = deviceRepo;
        this.replacementRepo = replacementRepo;
    }

    public record RegisterDeviceRequest(
        @NotBlank String installationSecret,
        @NotBlank String platform,
        @NotBlank String deviceModel,
        String osVersion,
        String appVersion,
        String attestationStatus,
        String pushToken
    ) {}

    public record ReplacementSubmitRequest(
        @NotBlank String installationSecret,
        @NotBlank String platform,
        @NotBlank String deviceModel,
        @NotBlank String reason
    ) {}

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<DeviceService.RegisterDeviceResult>> register(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @Valid @RequestBody RegisterDeviceRequest req,
        HttpServletRequest http
    ) {
        var result = deviceService.registerOrVerifyDevice(
            principal.userId(),
            principal.email(),
            req.installationSecret(),
            req.platform(),
            req.deviceModel(),
            req.osVersion(),
            req.appVersion(),
            req.attestationStatus(),
            req.pushToken(),
            http.getRemoteAddr()
        );
        if (result.conflictDetected()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiResponse<>(false, result, new ApiResponse.ApiError(
                    "DEVICE_LIMIT_CONFLICT",
                    "An active JSS mobile device is already bound to this account."
                ), java.time.Instant.now(), java.util.UUID.randomUUID().toString()));
        }
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @GetMapping("/current")
    public ApiResponse<Map<String, Object>> current(@AuthenticationPrincipal AuthenticatedPrincipal principal) {
        DeviceRegistrationDoc active = deviceRepo.findByUserIdAndStatus(principal.userId(), "ACTIVE").orElse(null);
        List<DeviceReplacementRequestDoc> requests = replacementRepo.findByUserIdOrderByCreatedAtDesc(principal.userId());
        return ApiResponse.ok(Map.of(
            "activeDevice", active == null ? Map.of() : active,
            "replacementRequests", requests
        ));
    }

    @PostMapping("/replacement-requests")
    public ApiResponse<DeviceReplacementRequestDoc> submitReplacement(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @Valid @RequestBody ReplacementSubmitRequest req,
        HttpServletRequest http
    ) {
        return ApiResponse.ok(deviceService.submitReplacementRequest(
            principal.userId(),
            req.installationSecret(),
            req.platform(),
            req.deviceModel(),
            req.reason(),
            http.getRemoteAddr()
        ));
    }

    @GetMapping("/replacement-requests")
    public ApiResponse<List<DeviceReplacementRequestDoc>> listReplacements(
        @AuthenticationPrincipal AuthenticatedPrincipal principal
    ) {
        return ApiResponse.ok(replacementRepo.findByUserIdOrderByCreatedAtDesc(principal.userId()));
    }

    @PostMapping("/push-token")
    public ApiResponse<Map<String, Boolean>> updatePushToken(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @RequestBody Map<String, String> body
    ) {
        String pushToken = body != null ? body.get("pushToken") : null;
        if (pushToken != null && !pushToken.isBlank()) {
            deviceRepo.findByUserIdAndStatus(principal.userId(), "ACTIVE").ifPresent(active -> {
                active.setPushToken(pushToken.trim());
                active.setUpdatedAt(java.time.Instant.now());
                deviceRepo.save(active);
            });
        }
        return ApiResponse.ok(Map.of("updated", pushToken != null && !pushToken.isBlank()));
    }
}
