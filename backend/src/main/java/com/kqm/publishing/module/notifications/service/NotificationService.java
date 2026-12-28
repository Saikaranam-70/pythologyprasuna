package com.kqm.publishing.module.notifications.service;

import com.kqm.publishing.common.config.AppProperties;
import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.infrastructure.persistence.mongo.document.NotificationDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.NotificationMongoRepository;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    public static final String BROADCAST_RECIPIENT_ID = "ALL";
    public static final String CHANNEL_IN_APP = "IN_APP";
    private static final Set<String> EXCLUDED_IN_APP_TEMPLATES = Set.of(
            "LOGIN_OTP",
            "OTP_LOGIN",
            "ADMIN_OTP",
            "ADMIN_LOGIN_OTP",
            "ADMIN_MFA",
            "SUPPORT_INQUIRY");

    private final NotificationMongoRepository notificationRepo;
    private final JavaMailSender mailSender;
    private final AppProperties properties;

    @Value("${spring.mail.username:}")
    private String smtpUsername = "";

    @Value("${spring.mail.password:}")
    private String smtpPassword = "";

    @Value("${app.notifications.brevo-api-key:}")
    private String brevoApiKey = "";

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    public record NotificationItemDto(
            String id,
            String templateCode,
            String category,
            String title,
            String body,
            boolean read,
            String actionRoute,
            String bookSlug,
            Instant createdAt) {
    }

    public record NotificationFeedResult(
            long unreadCount,
            List<NotificationItemDto> items) {
    }

    public NotificationService(
            NotificationMongoRepository notificationRepo,
            ObjectProvider<JavaMailSender> mailSenderProvider,
            AppProperties properties) {
        this.notificationRepo = notificationRepo;
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.properties = properties;
    }

    @Async
    public void sendEmail(String recipientId, String toEmail, String templateCode, String subject, String body) {
        deliverEmail(recipientId, toEmail, templateCode, subject, body, false);
    }

    public void sendEmailSync(String recipientId, String toEmail, String templateCode, String subject, String body) {
        deliverEmail(recipientId, toEmail, templateCode, subject, body, true);
    }

    private boolean isBrevoHttpConfigured() {
        return brevoApiKey != null && !brevoApiKey.isBlank();
    }

    private boolean isSmtpConfigured() {
        boolean hasCreds = smtpUsername != null && !smtpUsername.isBlank()
                && smtpPassword != null && !smtpPassword.isBlank();
        return mailSender != null && (properties.notifications().mailEnabled() || hasCreds);
    }

    private void deliverEmail(
            String recipientId,
            String toEmail,
            String templateCode,
            String subject,
            String body,
            boolean throwOnFailure) {
        String auditBody = isSensitiveTemplate(templateCode)
                ? "[REDACTED VERIFICATION EMAIL]"
                : body;
        NotificationDoc doc = new NotificationDoc();
        doc.setRecipientType("USER");
        doc.setRecipientId(recipientId);
        doc.setChannel("EMAIL");
        doc.setTemplateCode(templateCode);
        doc.setTitle(subject);
        doc.setBody(auditBody);
        doc.setMetadata(Map.of("to", toEmail));

        String htmlBody = buildHtmlEmail(templateCode, subject, body);
        String from = properties.notifications().fromAddress();
        if (from == null || from.isBlank()) {
            from = "Pathology Prasuna <pathologyprasuna@gmail.com>";
        }

        if (isBrevoHttpConfigured()) {
            try {
                sendViaBrevoHttp(from, toEmail, subject, body, htmlBody);
                doc.setDeliveryStatus("SENT");
                notificationRepo.save(doc);
                log.info("Brevo HTTPS API email delivered: template={} to={}", templateCode, toEmail);
                return;
            } catch (Exception ex) {
                log.error("Failed sending Brevo HTTPS API email {} to {}: {}", templateCode, toEmail, ex.getMessage());
                if (!isSmtpConfigured()) {
                    doc.setDeliveryStatus("FAILED");
                    notificationRepo.save(doc);
                    if (throwOnFailure) {
                        throw new AppException(
                                HttpStatus.BAD_GATEWAY,
                                "EMAIL_DELIVERY_FAILED",
                                "Unable to deliver verification email right now. Please try again in a moment.");
                    }
                    return;
                }
            }
        }

        if (isSmtpConfigured()) {
            try {
                MimeMessage mime = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(mime, true, StandardCharsets.UTF_8.name());
                helper.setFrom(from);
                helper.setTo(toEmail);
                helper.setSubject(subject);
                helper.setText(body, htmlBody);
                mailSender.send(mime);
                doc.setDeliveryStatus("SENT");
                notificationRepo.save(doc);
                log.info("Brevo SMTP email delivered: template={} to={}", templateCode, toEmail);
            } catch (Exception ex) {
                log.error("Failed sending Brevo SMTP email {} to {}: {}", templateCode, toEmail, ex.getMessage());
                doc.setDeliveryStatus("FAILED");
                notificationRepo.save(doc);
                if (throwOnFailure) {
                    throw new AppException(
                            HttpStatus.BAD_GATEWAY,
                            "EMAIL_DELIVERY_FAILED",
                            "Unable to deliver verification email right now. Please try again in a moment.");
                }
            }
        } else {
            log.warn("[MAIL-DISABLED] Brevo not configured; skipped {} to={}", templateCode, toEmail);
            doc.setDeliveryStatus("SKIPPED_NO_SMTP");
            notificationRepo.save(doc);
        }
    }

    private void sendViaBrevoHttp(String rawFrom, String toEmail, String subject, String textBody, String htmlBody)
            throws Exception {
        String senderName = "Pathology Prasuna";
        String senderEmail = rawFrom.trim();
        int lt = senderEmail.indexOf('<');
        int gt = senderEmail.indexOf('>');
        if (lt >= 0 && gt > lt) {
            senderName = senderEmail.substring(0, lt).trim().replace("\"", "");
            senderEmail = senderEmail.substring(lt + 1, gt).trim();
        }
        JSONObject payload = new JSONObject()
                .put("sender", new JSONObject().put("name", senderName).put("email", senderEmail))
                .put("to", new JSONArray().put(new JSONObject().put("email", toEmail)))
                .put("subject", subject)
                .put("htmlContent", htmlBody)
                .put("textContent", textBody);

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("https://api.brevo.com/v3/smtp/email"))
                .timeout(Duration.ofSeconds(12))
                .header("accept", "application/json")
                .header("content-type", "application/json")
                .header("api-key", brevoApiKey.trim())
                .POST(HttpRequest.BodyPublishers.ofString(payload.toString(), StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
            throw new IllegalStateException("Brevo HTTP " + resp.statusCode() + ": " + resp.body());
        }
    }

    private String buildHtmlEmail(String templateCode, String subject, String plainBody) {
        String safeSubject = escapeHtml(subject);
        String formattedBody = escapeHtml(plainBody).replace("\n", "<br/>");
        String otpBlock = "";
        if ("LOGIN_OTP".equals(templateCode)) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\b(\\d{6})\\b").matcher(plainBody);
            if (m.find()) {
                otpBlock = "<div style=\"margin:20px 0;padding:16px 24px;background:#F6F8FC;border:1.5px solid #C99A3B;border-radius:12px;text-align:center;\">"
                        + "<div style=\"font-size:11px;font-weight:700;letter-spacing:2px;color:#64748B;text-transform:uppercase;margin-bottom:6px;\">Your Verification Code</div>"
                        + "<div style=\"font-family:monospace;font-size:32px;font-weight:800;letter-spacing:8px;color:#101E34;\">"
                        + m.group(1) + "</div>"
                        + "<div style=\"font-size:12px;color:#64748B;margin-top:6px;\">Expires in 10 minutes • Do not share this code</div>"
                        + "</div>";
            }
        }
        return "<!DOCTYPE html><html><body style=\"margin:0;padding:24px;background:#FAF7F0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;color:#142039;\">"
                + "<div style=\"max-width:540px;margin:0 auto;background:#FFFFFF;border:1px solid #E5DFD2;border-radius:16px;overflow:hidden;\">"
                + "<div style=\"background:#0A183D;padding:20px 24px;color:#FFFFFF;\">"
                + "<div style=\"font-size:11px;font-weight:700;letter-spacing:1.8px;color:#F5C542;text-transform:uppercase;\">Knowledge of Quantum Medicine</div>"
                + "<div style=\"font-size:18px;font-weight:700;margin-top:4px;\">" + safeSubject + "</div>"
                + "</div>"
                + "<div style=\"padding:24px;font-size:14px;line-height:1.65;color:#1F2937;\">"
                + otpBlock
                + "<p style=\"margin:0 0 14px 0;\">" + formattedBody + "</p>"
                + "<hr style=\"border:none;border-top:1px solid #E5E7EB;margin:20px 0;\"/>"
                + "<p style=\"margin:0;font-size:12px;color:#6B7280;\">Pathology Prasuna • Dr. Siva Kumar, MBBS, MD (Pathology) • JSS Mobile Reader</p>"
                + "</div></div></body></html>";
    }

    private String escapeHtml(String input) {
        if (input == null)
            return "";
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    @Async
    public void sendPush(String userId, String platform, String pushToken, String templateCode, String title,
            String body) {
        NotificationDoc doc = new NotificationDoc();
        doc.setRecipientType("USER");
        doc.setRecipientId(userId);
        doc.setChannel("PUSH");
        doc.setTemplateCode(templateCode);
        doc.setTitle(title);
        doc.setBody(body);

        if (pushToken == null || pushToken.isBlank()) {
            doc.setDeliveryStatus("SKIPPED_NO_TOKEN");
        } else if (("ANDROID".equalsIgnoreCase(platform) && properties.notifications().fcmEnabled())
                || ("IOS".equalsIgnoreCase(platform) && properties.notifications().apnsEnabled())) {
            // Production FCM HTTP v1 / APNs HTTP/2 dispatcher hook
            log.info("[PUSH-DISPATCH] platform={} user={} template={}", platform, userId, templateCode);
            doc.setDeliveryStatus("SENT");
        } else {
            log.info("[PUSH-LOG] platform={} user={} title={}", platform, userId, title);
            doc.setDeliveryStatus("QUEUED");
        }
        notificationRepo.save(doc);
    }

    public NotificationDoc recordInAppNotification(
            String userId,
            String templateCode,
            String title,
            String body,
            Map<String, Object> metadata) {
        NotificationDoc doc = new NotificationDoc();
        doc.setRecipientType("USER");
        doc.setRecipientId(userId);
        doc.setChannel("IN_APP");
        doc.setTemplateCode(templateCode);
        doc.setTitle(title);
        doc.setBody(body);
        doc.setMetadata(metadata != null ? metadata : Map.of());
        doc.setDeliveryStatus("SENT");
        return notificationRepo.save(doc);
    }

    public NotificationDoc recordBroadcastNotification(
            String templateCode,
            String title,
            String body,
            Map<String, Object> metadata) {
        NotificationDoc doc = new NotificationDoc();
        doc.setRecipientType("BROADCAST");
        doc.setRecipientId(BROADCAST_RECIPIENT_ID);
        doc.setChannel("IN_APP");
        doc.setTemplateCode(templateCode);
        doc.setTitle(title);
        doc.setBody(body);
        doc.setMetadata(metadata != null ? metadata : Map.of());
        doc.setDeliveryStatus("SENT");
        return notificationRepo.save(doc);
    }

    public NotificationFeedResult getFeedForUser(String userId) {
        ensureStarterBroadcasts();
        List<NotificationDoc> rawDocs = notificationRepo.findTop50ByRecipientIdInAndChannelOrderByCreatedAtDesc(
                List.of(userId, BROADCAST_RECIPIENT_ID), CHANNEL_IN_APP);
        List<NotificationItemDto> items = rawDocs.stream()
                .filter(this::isInAppFeedEligible)
                .map(d -> toDto(d, userId))
                .toList();
        long unreadCount = items.stream().filter(i -> !i.read()).count();
        return new NotificationFeedResult(unreadCount, items);
    }

    private boolean isSensitiveTemplate(String templateCode) {
        if (templateCode == null || templateCode.isBlank()) {
            return false;
        }
        String normalized = templateCode.trim().toUpperCase(Locale.ROOT);
        return EXCLUDED_IN_APP_TEMPLATES.contains(normalized)
                || normalized.contains("OTP")
                || normalized.contains("MFA");
    }

    private boolean isInAppFeedEligible(NotificationDoc doc) {
        if (doc == null) {
            return false;
        }
        if (doc.getChannel() != null && !CHANNEL_IN_APP.equalsIgnoreCase(doc.getChannel())) {
            return false;
        }
        return !isSensitiveTemplate(doc.getTemplateCode());
    }

    public void markRead(String notificationId, String userId) {
        notificationRepo.findById(notificationId).ifPresent(doc -> {
            if (BROADCAST_RECIPIENT_ID.equals(doc.getRecipientId())) {
                Set<String> readers = doc.getReadByUserIds() != null
                        ? new HashSet<>(doc.getReadByUserIds())
                        : new HashSet<>();
                if (readers.add(userId)) {
                    doc.setReadByUserIds(readers);
                    notificationRepo.save(doc);
                }
            } else if (userId.equals(doc.getRecipientId()) && doc.getReadAt() == null) {
                doc.setReadAt(Instant.now());
                notificationRepo.save(doc);
            }
        });
    }

    public void markAllRead(String userId) {
        List<NotificationDoc> docs = notificationRepo.findTop50ByRecipientIdInAndChannelOrderByCreatedAtDesc(
                List.of(userId, BROADCAST_RECIPIENT_ID), CHANNEL_IN_APP);
        Instant now = Instant.now();
        for (NotificationDoc doc : docs) {
            if (!isInAppFeedEligible(doc)) {
                continue;
            }
            if (BROADCAST_RECIPIENT_ID.equals(doc.getRecipientId())) {
                Set<String> readers = doc.getReadByUserIds() != null
                        ? new HashSet<>(doc.getReadByUserIds())
                        : new HashSet<>();
                if (readers.add(userId)) {
                    doc.setReadByUserIds(readers);
                    notificationRepo.save(doc);
                }
            } else if (userId.equals(doc.getRecipientId()) && doc.getReadAt() == null) {
                doc.setReadAt(now);
                notificationRepo.save(doc);
            }
        }
    }

    private void ensureStarterBroadcasts() {
        if (notificationRepo.countByRecipientId(BROADCAST_RECIPIENT_ID) > 0) {
            return;
        }
        recordBroadcastNotification(
                "WELCOME_ANNOUNCEMENT",
                "Welcome to JSS by Knowledge of Quantum Medicine",
                "Explore pathology & medical editions authored by Dr. Siva Kumar and track reading progress seamlessly.",
                Map.of("actionRoute", "explore"));
        recordBroadcastNotification(
                "NEW_BOOK_RELEASE",
                "New Pathology Editions Available",
                "Browse the latest curated PDF & EPUB medical study companions inside Explore.",
                Map.of("actionRoute", "explore"));
    }

    private NotificationItemDto toDto(NotificationDoc doc, String userId) {
        boolean isBroadcast = BROADCAST_RECIPIENT_ID.equals(doc.getRecipientId());
        boolean isRead = isBroadcast
                ? (doc.getReadByUserIds() != null && doc.getReadByUserIds().contains(userId))
                : doc.getReadAt() != null;

        Map<String, Object> meta = doc.getMetadata() != null ? doc.getMetadata() : Map.of();
        String actionRoute = meta.get("actionRoute") != null ? String.valueOf(meta.get("actionRoute")) : null;
        String bookSlug = meta.get("bookSlug") != null ? String.valueOf(meta.get("bookSlug")) : null;

        return new NotificationItemDto(
                doc.getId(),
                doc.getTemplateCode(),
                resolveCategory(doc.getTemplateCode()),
                doc.getTitle(),
                doc.getBody(),
                isRead,
                actionRoute,
                bookSlug,
                doc.getCreatedAt());
    }

    private String resolveCategory(String templateCode) {
        if (templateCode == null)
            return "ANNOUNCEMENT";
        if (templateCode.contains("PURCHASE") || templateCode.contains("ORDER"))
            return "ORDER";
        if (templateCode.contains("DEVICE"))
            return "DEVICE";
        if (templateCode.contains("RELEASE") || templateCode.contains("BOOK"))
            return "RELEASE";
        return "ANNOUNCEMENT";
    }
}
