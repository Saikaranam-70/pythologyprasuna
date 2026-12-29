package com.kqm.publishing.module.auth;

import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.infrastructure.persistence.mongo.document.BookContentVersionDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.BookDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.EntitlementDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.OrderDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.UserDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.UserProfileDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookContentVersionMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.EntitlementMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.OrderMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.UserMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.UserProfileMongoRepository;
import com.kqm.publishing.module.auth.service.PlayReviewAccountService;
import com.kqm.publishing.module.content.service.BookContentStorageService;
import com.kqm.publishing.module.entitlements.service.EntitlementService;
import com.kqm.publishing.module.notifications.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlayReviewAccountTest {

    @SuppressWarnings("unchecked")
    @Test
    void seedsReviewerAccountsWithPaidOrdersAndUnlockedBooks() {
        List<UserDoc> users = new ArrayList<>();
        List<UserProfileDoc> profiles = new ArrayList<>();
        List<OrderDoc> orders = new ArrayList<>();
        List<EntitlementDoc> entitlements = new ArrayList<>();

        BookDoc bookWithoutContent = new BookDoc();
        bookWithoutContent.setId("b-1");
        bookWithoutContent.setTitle("Book Without File");
        bookWithoutContent.setPriceMinor(49900L);
        bookWithoutContent.setStatus("PUBLISHED");

        BookDoc bookWithContent = new BookDoc();
        bookWithContent.setId("b-2");
        bookWithContent.setTitle("Systemic Pathology Atlas");
        bookWithContent.setPriceMinor(89900L);
        bookWithContent.setStatus("PUBLISHED");

        BookContentVersionDoc activeVersion = new BookContentVersionDoc();
        activeVersion.setId("v-1");
        activeVersion.setBookId("b-2");
        activeVersion.setActive(true);

        UserMongoRepository userRepo = mock(UserMongoRepository.class);
        when(userRepo.findByEmailIgnoreCase(any())).thenAnswer(inv -> {
            String target = inv.getArgument(0);
            return users.stream().filter(u -> target.equalsIgnoreCase(u.getEmail())).findFirst();
        });
        when(userRepo.save(any(UserDoc.class))).thenAnswer(inv -> {
            UserDoc u = inv.getArgument(0);
            users.removeIf(x -> x.getId().equals(u.getId()));
            users.add(u);
            return u;
        });

        UserProfileMongoRepository profileRepo = mock(UserProfileMongoRepository.class);
        when(profileRepo.findByUserId(any())).thenAnswer(inv -> {
            String uid = inv.getArgument(0);
            return profiles.stream().filter(p -> uid.equals(p.getUserId())).findFirst();
        });
        when(profileRepo.save(any(UserProfileDoc.class))).thenAnswer(inv -> {
            UserProfileDoc p = inv.getArgument(0);
            profiles.removeIf(x -> p.getUserId().equals(x.getUserId()));
            profiles.add(p);
            return p;
        });

        BookMongoRepository bookRepo = mock(BookMongoRepository.class);
        when(bookRepo.findByStatus("PUBLISHED")).thenReturn(List.of(bookWithoutContent, bookWithContent));

        BookContentVersionMongoRepository versionRepo = mock(BookContentVersionMongoRepository.class);
        when(versionRepo.findByBookIdAndActiveTrue("b-1")).thenReturn(Optional.empty());
        when(versionRepo.findByBookIdAndActiveTrue("b-2")).thenReturn(Optional.of(activeVersion));

        OrderMongoRepository orderRepo = mock(OrderMongoRepository.class);
        when(orderRepo.findByOrderNumber(any())).thenAnswer(inv -> {
            String num = inv.getArgument(0);
            return orders.stream().filter(o -> num.equals(o.getOrderNumber())).findFirst();
        });
        when(orderRepo.save(any(OrderDoc.class))).thenAnswer(inv -> {
            OrderDoc o = inv.getArgument(0);
            orders.removeIf(x -> x.getId().equals(o.getId()));
            orders.add(o);
            return o;
        });

        EntitlementMongoRepository entitlementRepo = mock(EntitlementMongoRepository.class);
        when(entitlementRepo.findByUserIdAndBookIdAndStatus(any(), any(), any())).thenAnswer(inv -> {
            String uid = inv.getArgument(0);
            String bid = inv.getArgument(1);
            String st = inv.getArgument(2);
            return entitlements.stream()
                .filter(e -> uid.equals(e.getUserId()) && bid.equals(e.getBookId()) && st.equals(e.getStatus()))
                .findFirst();
        });
        when(entitlementRepo.save(any(EntitlementDoc.class))).thenAnswer(inv -> {
            EntitlementDoc e = inv.getArgument(0);
            entitlements.add(e);
            return e;
        });

        EntitlementService entitlementService = new EntitlementService(entitlementRepo);
        ObjectProvider<NotificationService> notifProvider = mock(ObjectProvider.class);
        ObjectProvider<BookContentStorageService> storageProvider = mock(ObjectProvider.class);
        PlayReviewAccountService service = new PlayReviewAccountService(
            userRepo, profileRepo, bookRepo, versionRepo, orderRepo, entitlementRepo,
            entitlementService, notifProvider, storageProvider
        );

        assertThat(service.isReviewerEmail("REVIEWER@PATHOLOGYPRASUNA.COM")).isTrue();
        assertThat(service.isReviewerEmail("playreview@pathologyprasuna.com")).isTrue();
        service.verifyReviewerOtp("482910");
        assertThrows(AppException.class, () -> service.verifyReviewerOtp("000000"));

        UserDoc primary = service.ensureReviewerUserAndEntitlements();
        assertThat(primary).isNotNull();
        assertThat(users).hasSize(2);
        assertThat(orders).hasSize(2);
        assertThat(orders).allMatch(o -> "PAID".equals(o.getStatus()) && o.getItems().size() == 2);
        assertThat(entitlements).hasSize(4);
        assertThat(entitlements).allMatch(e -> "PLAY_REVIEW_PURCHASE".equals(e.getSourceType()));
    }
}
