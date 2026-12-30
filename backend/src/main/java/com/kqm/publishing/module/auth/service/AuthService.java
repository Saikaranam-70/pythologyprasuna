package com.kqm.publishing.module.auth.service;

import com.kqm.publishing.common.config.AppProperties;
import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.common.security.JwtService;
import com.kqm.publishing.common.security.RateLimitService;
import com.kqm.publishing.infrastructure.persistence.mongo.document.AdminDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.UserDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.UserProfileDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.AdminMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.UserMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.UserProfileMongoRepository;
import com.kqm.publishing.module.audit.service.AuditService;
import com.kqm.publishing.module.notifications.service.NotificationService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class AuthService {
    private final UserMongoRepository userRepo;
    private final UserProfileMongoRepository profileRepo;
    private final AdminMongoRepository adminRepo;
    private final OtpStoreService otpStore;
    private final RefreshTokenStoreService refreshStore;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final RateLimitService rateLimitService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final AppProperties properties;
    private final PlayReviewAccountService playReviewAccountService;

    @Value("${app.security.admin-email:pathologyprasuna@gmail.com}")
    private String allowedAdminEmail = "pathologyprasuna@gmail.com";

    public record AuthTokenBundle(
        String accessToken,
        String refreshToken,
        String userId,
        String email,
        boolean authenticated,
        boolean isNewUser,
        boolean profileCompleted
    ) {
        public AuthTokenBundle(
            String accessToken,
            String refreshToken,
            String userId,
            String email,
            boolean authenticated
        ) {
            this(accessToken, refreshToken, userId, email, authenticated, false, true);
        }
    }

    public record AdminLoginStepResponse(
        boolean mfaRequired,
        String mfaChallengeToken,
        AuthTokenBundle tokens
    ) {}

    public AuthService(
        UserMongoRepository userRepo,
        UserProfileMongoRepository profileRepo,
        AdminMongoRepository adminRepo,
        OtpStoreService otpStore,
        RefreshTokenStoreService refreshStore,
        JwtService jwtService,
        PasswordEncoder passwordEncoder,
        RateLimitService rateLimitService,
        NotificationService notificationService,
        AuditService auditService,
        AppProperties properties,
        ObjectProvider<PlayReviewAccountService> playReviewProvider
    ) {
        this.userRepo = userRepo;
        this.profileRepo = profileRepo;
        this.adminRepo = adminRepo;
        this.otpStore = otpStore;
        this.refreshStore = refreshStore;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.rateLimitService = rateLimitService;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.properties = properties;
        this.playReviewAccountService = playReviewProvider.getIfAvailable();
    }

    private String normalizeCustomerIdentifier(String rawInput) {
        String lower = rawInput == null ? "" : rawInput.trim().toLowerCase();
        if (!lower.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw AppException.badRequest("INVALID_EMAIL", "Please enter a valid email address.");
        }
        return lower;
    }

    public void requestCustomerOtp(String rawEmail, String clientIp) {
        String email = normalizeCustomerIdentifier(rawEmail);
        rateLimitService.checkLimit("otp-req:" + clientIp, 60, Duration.ofMinutes(10));

        if (playReviewAccountService != null && playReviewAccountService.isReviewerEmail(email)) {
            return;
        }

        rateLimitService.checkLimit("otp-email:" + email, 20, Duration.ofMinutes(15));

        UserDoc user = userRepo.findByEmailIgnoreCase(email).orElseGet(() -> {
            UserDoc created = new UserDoc();
            created.setEmail(email);
            return userRepo.save(created);
        });

        if (!"ACTIVE".equals(user.getStatus())) {
            throw AppException.forbidden("ACCOUNT_SUSPENDED", "This account is suspended. Contact support.");
        }

        String code = otpStore.createOtp(email);
        notificationService.sendEmailSync(
            user.getId(),
            email,
            "LOGIN_OTP",
            "Your Knowledge of Quantum Medicine Verification Code",
            "Your single-use verification code is: " + code + "\nValid for 10 minutes. Do not share this code."
        );
    }

    public AuthTokenBundle verifyCustomerOtp(String rawEmail, String otp, String deviceId, String clientIp) {
        String email = normalizeCustomerIdentifier(rawEmail);
        rateLimitService.checkLimit("otp-verify:" + clientIp, 60, Duration.ofMinutes(10));

        if (playReviewAccountService != null && playReviewAccountService.isReviewerEmail(email)) {
            playReviewAccountService.verifyReviewerOtp(otp);
            playReviewAccountService.ensureReviewerUser(email);
        } else {
            otpStore.verifyAndConsumeOtp(email, otp);
        }

        UserDoc user = userRepo.findByEmailIgnoreCase(email)
            .orElseThrow(() -> AppException.notFound("USER_NOT_FOUND", "User account not found."));
        if (!"ACTIVE".equals(user.getStatus())) {
            throw AppException.forbidden("ACCOUNT_SUSPENDED", "This account is suspended.");
        }

        user.setEmailVerified(true);
        user.setLastLoginAt(Instant.now());
        user.setUpdatedAt(Instant.now());
        userRepo.save(user);

        boolean isNewProfile = false;
        UserProfileDoc profile = profileRepo.findByUserId(user.getId()).orElse(null);
        if (profile == null) {
            isNewProfile = true;
            profile = new UserProfileDoc();
            profile.setUserId(user.getId());
            profile.setContactEmail(email);
            profileRepo.save(profile);
        }
        boolean profileCompleted = profile.isProfileCompleted()
            || (profile.getFullName() != null && !profile.getFullName().isBlank());

        String accessToken = jwtService.issueCustomerAccessToken(user.getId(), user.getEmail(), deviceId);
        String refreshToken = refreshStore.issueRefreshToken(
            user.getId(), user.getEmail(), "CUSTOMER", deviceId, UUID.randomUUID().toString()
        );
        auditService.record("USER", user.getId(), clientIp, "CUSTOMER_OTP_LOGIN", "USER", user.getId(), "Verified email OTP login");
        return new AuthTokenBundle(accessToken, refreshToken, user.getId(), user.getEmail(), true, isNewProfile, profileCompleted);
    }

    public AuthTokenBundle refresh(String rawRefreshToken) {
        var session = refreshStore.rotateAndConsume(rawRefreshToken);
        String newAccess;
        if ("ADMIN".equals(session.realm())) {
            AdminDoc admin = adminRepo.findById(session.userId())
                .orElseThrow(() -> AppException.unauthorized("ADMIN_NOT_FOUND", "Admin account not found."));
            List<String> authorities = admin.getRoleCodes().stream().map(r -> "ROLE_" + r).toList();
            newAccess = jwtService.issueAdminAccessToken(admin.getId(), admin.getEmail(), authorities);
        } else {
            if (!userRepo.findById(session.userId()).map(u -> "ACTIVE".equals(u.getStatus())).orElse(false)) {
                throw AppException.unauthorized("ACCOUNT_INACTIVE", "Account no longer active.");
            }
            newAccess = jwtService.issueCustomerAccessToken(session.userId(), session.email(), session.deviceId());
        }
        String newRefresh = refreshStore.issueRefreshToken(
            session.userId(), session.email(), session.realm(), session.deviceId(), session.familyId()
        );
        return new AuthTokenBundle(newAccess, newRefresh, session.userId(), session.email(), true);
    }

    public void logout(String rawRefreshToken) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            try {
                var session = refreshStore.rotateAndConsume(rawRefreshToken);
                refreshStore.revokeFamily(session.familyId());
            } catch (Exception ignored) {}
        }
    }

    public void requestAdminOtp(String rawEmail, String clientIp) {
        String email = rawEmail == null ? "" : rawEmail.trim().toLowerCase();
        String expectedAdmin = allowedAdminEmail.trim().toLowerCase();
        if (!email.equals(expectedAdmin)) {
            throw AppException.forbidden(
                "UNAUTHORIZED_ADMIN_EMAIL",
                "Admin OTP login is restricted exclusively to " + expectedAdmin + "."
            );
        }
        rateLimitService.checkLimit("admin-otp-req:" + clientIp, 30, Duration.ofMinutes(15));
        rateLimitService.checkLimit("admin-otp-email:" + email, 15, Duration.ofMinutes(15));

        AdminDoc admin = adminRepo.findByEmailIgnoreCase(email).orElseGet(() -> {
            AdminDoc created = new AdminDoc();
            created.setEmail(email);
            created.setFullName("Dr. Siva Kumar (Admin)");
            created.setRoleCodes(List.of("SUPER_ADMIN"));
            created.setMfaEnabled(false);
            created.setStatus("ACTIVE");
            return adminRepo.save(created);
        });

        if (!"ACTIVE".equals(admin.getStatus())) {
            throw AppException.forbidden("ADMIN_DISABLED", "Admin account is disabled.");
        }

        String code = otpStore.createOtp("admin:" + email);
        notificationService.sendEmailSync(
            admin.getId(),
            email,
            "LOGIN_OTP",
            "Knowledge of Quantum Medicine Admin Verification Code",
            "Your single-use Admin Console verification code is: " + code + "\nValid for 10 minutes. Do not share this code."
        );
    }

    public AuthTokenBundle verifyAdminOtp(String rawEmail, String otp, String clientIp) {
        String email = rawEmail == null ? "" : rawEmail.trim().toLowerCase();
        String expectedAdmin = allowedAdminEmail.trim().toLowerCase();
        if (!email.equals(expectedAdmin)) {
            throw AppException.forbidden("UNAUTHORIZED_ADMIN_EMAIL", "Only " + expectedAdmin + " is authorized.");
        }
        rateLimitService.checkLimit("admin-otp-verify:" + clientIp, 30, Duration.ofMinutes(15));

        otpStore.verifyAndConsumeOtp("admin:" + email, otp);

        AdminDoc admin = adminRepo.findByEmailIgnoreCase(email)
            .orElseThrow(() -> AppException.unauthorized("ADMIN_NOT_FOUND", "Admin account not found."));
        if (!"ACTIVE".equals(admin.getStatus())) {
            throw AppException.forbidden("ADMIN_DISABLED", "Admin account is disabled.");
        }
        return completeAdminSession(admin, clientIp);
    }

    public AdminLoginStepResponse adminLogin(String rawEmail, String password, String clientIp) {
        String email = rawEmail.trim().toLowerCase();
        rateLimitService.checkLimit("admin-login:" + clientIp, 20, Duration.ofMinutes(15));

        AdminDoc admin = adminRepo.findByEmailIgnoreCase(email)
            .orElseThrow(() -> AppException.unauthorized("INVALID_CREDENTIALS", "Invalid admin credentials."));

        if (admin.getLockedUntil() != null && admin.getLockedUntil().isAfter(Instant.now())) {
            throw AppException.forbidden("ADMIN_LOCKED", "Account temporarily locked due to failed login attempts.");
        }

        if (!"ACTIVE".equals(admin.getStatus())) {
            throw AppException.forbidden("ADMIN_DISABLED", "Admin account is disabled.");
        }

        if (!passwordEncoder.matches(password, admin.getPasswordHash())) {
            int fails = admin.getFailedLoginAttempts() + 1;
            admin.setFailedLoginAttempts(fails);
            if (fails >= 5) {
                admin.setLockedUntil(Instant.now().plus(Duration.ofMinutes(30)));
            }
            adminRepo.save(admin);
            auditService.record("ADMIN", admin.getId(), clientIp, "ADMIN_LOGIN_FAILED", "ADMIN", admin.getId(), "Failed password attempt #" + fails);
            throw AppException.unauthorized("INVALID_CREDENTIALS", "Invalid admin credentials.");
        }

        admin.setFailedLoginAttempts(0);
        admin.setLockedUntil(null);
        adminRepo.save(admin);

        return new AdminLoginStepResponse(false, null, completeAdminSession(admin, clientIp));
    }

    private AuthTokenBundle completeAdminSession(AdminDoc admin, String clientIp) {
        admin.setLastLoginAt(Instant.now());
        admin.setLastLoginIp(clientIp);
        adminRepo.save(admin);

        List<String> authorities = admin.getRoleCodes().stream().map(r -> "ROLE_" + r).toList();
        String access = jwtService.issueAdminAccessToken(admin.getId(), admin.getEmail(), authorities);
        String refresh = refreshStore.issueRefreshToken(
            admin.getId(), admin.getEmail(), "ADMIN", null, UUID.randomUUID().toString()
        );
        auditService.record("ADMIN", admin.getId(), clientIp, "ADMIN_LOGIN_SUCCESS", "ADMIN", admin.getId(), "Admin authenticated");
        return new AuthTokenBundle(access, refresh, admin.getId(), admin.getEmail(), true);
    }
}
