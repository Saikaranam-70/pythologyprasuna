package com.kqm.publishing.module.notifications.controller;

import com.kqm.publishing.common.api.ApiResponse;
import com.kqm.publishing.common.security.AuthenticatedPrincipal;
import com.kqm.publishing.module.notifications.service.NotificationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {
    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ApiResponse<NotificationService.NotificationFeedResult> getMyNotifications(
        @AuthenticationPrincipal AuthenticatedPrincipal principal
    ) {
        return ApiResponse.ok(notificationService.getFeedForUser(principal.userId()));
    }

    @PostMapping("/{notificationId}/read")
    public ApiResponse<Map<String, Boolean>> markRead(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String notificationId
    ) {
        notificationService.markRead(notificationId, principal.userId());
        return ApiResponse.ok(Map.of("read", true));
    }

    @PostMapping("/read-all")
    public ApiResponse<Map<String, Boolean>> markAllRead(
        @AuthenticationPrincipal AuthenticatedPrincipal principal
    ) {
        notificationService.markAllRead(principal.userId());
        return ApiResponse.ok(Map.of("allRead", true));
    }
}
