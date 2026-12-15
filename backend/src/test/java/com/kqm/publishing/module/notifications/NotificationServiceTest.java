package com.kqm.publishing.module.notifications;

import com.kqm.publishing.common.config.AppProperties;
import com.kqm.publishing.infrastructure.persistence.mongo.document.NotificationDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.NotificationMongoRepository;
import com.kqm.publishing.module.notifications.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class NotificationServiceTest {

    @SuppressWarnings("unchecked")
    private NotificationService createService(List<NotificationDoc> store) {
        NotificationMongoRepository repo = Mockito.mock(NotificationMongoRepository.class);
        when(repo.save(any(NotificationDoc.class))).thenAnswer(inv -> {
            NotificationDoc doc = inv.getArgument(0);
            store.removeIf(d -> d.getId().equals(doc.getId()));
            store.add(doc);
            return doc;
        });
        when(repo.countByRecipientId(NotificationService.BROADCAST_RECIPIENT_ID))
            .thenAnswer(inv -> store.stream()
                .filter(d -> NotificationService.BROADCAST_RECIPIENT_ID.equals(d.getRecipientId()))
                .count());
        when(repo.findTop50ByRecipientIdInOrderByCreatedAtDesc(any()))
            .thenAnswer(inv -> {
                List<String> ids = inv.getArgument(0);
                return store.stream()
                    .filter(d -> ids.contains(d.getRecipientId()))
                    .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                    .toList();
            });
        when(repo.findById(any())).thenAnswer(inv -> {
            String id = inv.getArgument(0);
            return store.stream().filter(d -> d.getId().equals(id)).findFirst();
        });

        ObjectProvider<JavaMailSender> mailProvider = Mockito.mock(ObjectProvider.class);
        AppProperties props = Mockito.mock(AppProperties.class, Mockito.RETURNS_DEEP_STUBS);
        return new NotificationService(repo, mailProvider, props);
    }

    @Test
    void feedFiltersOtpCodesAndTracksPerUserReadIsolationOnBroadcasts() {
        List<NotificationDoc> store = new ArrayList<>();
        NotificationService service = createService(store);

        NotificationDoc otp = new NotificationDoc();
        otp.setRecipientId("user-a");
        otp.setTemplateCode("OTP_LOGIN");
        otp.setTitle("Your OTP");
        otp.setBody("123456");
        otp.setCreatedAt(Instant.now());
        store.add(otp);

        NotificationDoc purchase = service.recordInAppNotification(
            "user-a",
            "PURCHASE_CONFIRMED",
            "Order Confirmed",
            "Book unlocked",
            Map.of("actionRoute", "library")
        );
        NotificationDoc broadcast = service.recordBroadcastNotification(
            "NEW_BOOK_RELEASE",
            "New Pathology Manual",
            "Explore now",
            Map.of("actionRoute", "book_details", "bookSlug", "pathology-manual")
        );

        var feedUserA = service.getFeedForUser("user-a");
        assertThat(feedUserA.unreadCount()).isEqualTo(2);
        assertThat(feedUserA.items()).extracting(NotificationService.NotificationItemDto::templateCode)
            .doesNotContain("OTP_LOGIN");

        service.markRead(broadcast.getId(), "user-a");

        var afterReadUserA = service.getFeedForUser("user-a");
        var feedUserB = service.getFeedForUser("user-b");
        assertThat(afterReadUserA.unreadCount()).isEqualTo(1);
        assertThat(feedUserB.unreadCount()).isEqualTo(1);

        service.markAllRead("user-a");
        assertThat(service.getFeedForUser("user-a").unreadCount()).isZero();
        assertThat(purchase.getReadAt()).isNotNull();
    }
}
