package com.kqm.publishing.module.notifications.service;

import com.kqm.publishing.common.config.AppProperties;
import com.kqm.publishing.infrastructure.persistence.mongo.document.NotificationDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.NotificationMongoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    public static final String BROADCAST_RECIPIENT_ID = "ALL";
    private static final Set<String> EXCLUDED_IN_APP_TEMPLATES = Set.of("OTP_LOGIN", "ADMIN_MFA", "SUPPORT_INQUIRY");

    private final NotificationMongoRepository notificationRepo;
    private final JavaMailSender mailSender;
    private final AppProperties properties;

    public record NotificationItemDto(
        String id,
        String templateCode,
        String category,
        String title,
        String body,
        boolean read,
        String actionRoute,
        String bookSlug,
        Instant createdAt
    ) {}

    public record NotificationFeedResult(
        long unreadCount,
        List<NotificationItemDto> items
    ) {}

    public NotificationService(
        NotificationMongoRepository notificationRepo,
        ObjectProvider<JavaMailSender> mailSenderProvider,
        AppProperties properties
    ) {
        this.notificationRepo = notificationRepo;
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.properties = properties;
    }

    @Async
    public void sendEmail(String recipientId, String toEmail, String templateCode, String subject, String body) {
        NotificationDoc doc = new NotificationDoc();
        doc.setRecipientType("USER");
        doc.setRecipientId(recipientId);
        doc.setChannel("EMAIL");
        doc.setTemplateCode(templateCode);
        doc.setTitle(subject);
        doc.setBody(body);
        doc.setMetadata(Map.of("to", toEmail));

        if (properties.notifications().mailEnabled() && mailSender != null) {
            try {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setFrom(properties.notifications().fromAddress());
                msg.setTo(toEmail);
                msg.setSubject(subject);
                msg.setText(body);
                mailSender.send(msg);
                doc.setDeliveryStatus("SENT");
            } catch (Exception ex) {
                log.error("Failed sending email {} to {}: {}", templateCode, toEmail, ex.getMessage());
                doc.setDeliveryStatus("FAILED");
            }
        } else {
            // Only logs body in local non-SMTP dev mode (MAIL_ENABLED=false) so dev OTPs can be inspected
            log.info("[MAIL-DEV-LOG] template={} to={} subject={} body={}", templateCode, toEmail, subject, body);
            doc.setDeliveryStatus("SENT");
        }
        notificationRepo.save(doc);
    }

    @Async
    public void sendPush(String userId, String platform, String pushToken, String templateCode, String title, String body) {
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
        Map<String, Object> metadata
    ) {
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
        Map<String, Object> metadata
    ) {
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
        List<NotificationDoc> rawDocs = notificationRepo.findTop50ByRecipientIdInOrderByCreatedAtDesc(
            List.of(userId, BROADCAST_RECIPIENT_ID)
        );
        List<NotificationItemDto> items = rawDocs.stream()
            .filter(d -> d.getTemplateCode() == null || !EXCLUDED_IN_APP_TEMPLATES.contains(d.getTemplateCode()))
            .map(d -> toDto(d, userId))
            .toList();
        long unreadCount = items.stream().filter(i -> !i.read()).count();
        return new NotificationFeedResult(unreadCount, items);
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
        List<NotificationDoc> docs = notificationRepo.findTop50ByRecipientIdInOrderByCreatedAtDesc(
            List.of(userId, BROADCAST_RECIPIENT_ID)
        );
        Instant now = Instant.now();
        for (NotificationDoc doc : docs) {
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
            Map.of("actionRoute", "explore")
        );
        recordBroadcastNotification(
            "NEW_BOOK_RELEASE",
            "New Pathology Editions Available",
            "Browse the latest curated PDF & EPUB medical study companions inside Explore.",
            Map.of("actionRoute", "explore")
        );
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
            doc.getCreatedAt()
        );
    }

    private String resolveCategory(String templateCode) {
        if (templateCode == null) return "ANNOUNCEMENT";
        if (templateCode.contains("PURCHASE") || templateCode.contains("ORDER")) return "ORDER";
        if (templateCode.contains("DEVICE")) return "DEVICE";
        if (templateCode.contains("RELEASE") || templateCode.contains("BOOK")) return "RELEASE";
        return "ANNOUNCEMENT";
    }
}
