package com.kqm.publishing.module.auth.controller;

import com.kqm.publishing.common.api.ApiResponse;
import com.kqm.publishing.module.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    public record OtpRequest(@NotBlank String email) {
    }

    public record OtpVerifyRequest(
            @NotBlank String email,
            @NotBlank @Pattern(regexp = "\\d{6}", message = "OTP must be 6 digits") String otp,
            String deviceId) {
    }

    public record RefreshRequest(@NotBlank String refreshToken) {
    }

    public record AdminOtpRequest(@NotBlank @Email String email) {
    }

    public record AdminOtpVerifyRequest(
            @NotBlank @Email String email,
            @NotBlank @Pattern(regexp = "\\d{6}", message = "OTP must be 6 digits") String otp) {
    }

    public record AdminLoginRequest(@NotBlank @Email String email, @NotBlank String password) {
    }

    private String clientIp(HttpServletRequest http) {
        String xff = http.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        String realIp = http.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        return http.getRemoteAddr();
    }

    @PostMapping("/otp/request")
    public ApiResponse<Map<String, Boolean>> requestOtp(@Valid @RequestBody OtpRequest req, HttpServletRequest http) {
        authService.requestCustomerOtp(req.email(), clientIp(http));
        return ApiResponse.ok(Map.of("sent", true));
    }

    @PostMapping("/otp/verify")
    public ApiResponse<AuthService.AuthTokenBundle> verifyOtp(@Valid @RequestBody OtpVerifyRequest req,
            HttpServletRequest http) {
        return ApiResponse
                .ok(authService.verifyCustomerOtp(req.email(), req.otp(), req.deviceId(), clientIp(http)));
    }

    @PostMapping("/token/refresh")
    public ApiResponse<AuthService.AuthTokenBundle> refresh(@Valid @RequestBody RefreshRequest req) {
        return ApiResponse.ok(authService.refresh(req.refreshToken()));
    }

    @PostMapping("/logout")
    public ApiResponse<Map<String, Boolean>> logout(@RequestBody(required = false) RefreshRequest req) {
        authService.logout(req != null ? req.refreshToken() : null);
        return ApiResponse.ok(Map.of("loggedOut", true));
    }

    @PostMapping("/admin/otp/request")
    public ApiResponse<Map<String, Boolean>> requestAdminOtp(@Valid @RequestBody AdminOtpRequest req,
            HttpServletRequest http) {
        authService.requestAdminOtp(req.email(), clientIp(http));
        return ApiResponse.ok(Map.of("sent", true));
    }

    @PostMapping("/admin/otp/verify")
    public ApiResponse<AuthService.AuthTokenBundle> verifyAdminOtp(@Valid @RequestBody AdminOtpVerifyRequest req,
            HttpServletRequest http) {
        return ApiResponse.ok(authService.verifyAdminOtp(req.email(), req.otp(), clientIp(http)));
    }

    @PostMapping("/admin/login")
    public ApiResponse<AuthService.AdminLoginStepResponse> adminLogin(@Valid @RequestBody AdminLoginRequest req,
            HttpServletRequest http) {
        return ApiResponse.ok(authService.adminLogin(req.email(), req.password(), clientIp(http)));
    }
}
