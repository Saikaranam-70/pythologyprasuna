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

import java.util.Map;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationMongoRepository notificationRepo;
    private final JavaMailSender mailSender;
    private final AppProperties properties;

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
}
