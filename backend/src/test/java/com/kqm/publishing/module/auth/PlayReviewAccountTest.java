package com.kqm.publishing.module.auth;

import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.infrastructure.persistence.mongo.document.BookContentVersionDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.BookDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.EntitlementDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.UserDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.UserProfileDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookContentVersionMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.EntitlementMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.UserMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.UserProfileMongoRepository;
import com.kqm.publishing.module.auth.service.PlayReviewAccountService;
import com.kqm.publishing.module.entitlements.service.EntitlementService;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlayReviewAccountTest {

    @Test
    void seedsReviewerAccountCompletedProfileAndReadableBooksWithStaticOtp() {
        List<UserDoc> users = new ArrayList<>();
        List<UserProfileDoc> profiles = new ArrayList<>();
        List<EntitlementDoc> entitlements = new ArrayList<>();

        BookDoc bookWithoutContent = new BookDoc();
        bookWithoutContent.setId("b-1");
        bookWithoutContent.setTitle("Book Without File");
        bookWithoutContent.setStatus("PUBLISHED");

        BookDoc bookWithContent = new BookDoc();
        bookWithContent.setId("b-2");
        bookWithContent.setTitle("Systemic Pathology Atlas");
        bookWithContent.setStatus("PUBLISHED");

        BookContentVersionDoc activeVersion = new BookContentVersionDoc();
        activeVersion.setId("v-1");
        activeVersion.setBookId("b-2");
        activeVersion.setActive(true);

        UserMongoRepository userRepo = mock(UserMongoRepository.class);
        when(userRepo.findByEmailIgnoreCase("reviewer@pathologyprasuna.com")).thenAnswer(inv -> users.stream().findFirst());
        when(userRepo.save(any(UserDoc.class))).thenAnswer(inv -> {
            UserDoc u = inv.getArgument(0);
            users.removeIf(x -> x.getId().equals(u.getId()));
            users.add(u);
            return u;
        });

        UserProfileMongoRepository profileRepo = mock(UserProfileMongoRepository.class);
        when(profileRepo.findByUserId(any())).thenAnswer(inv -> profiles.stream().findFirst());
        when(profileRepo.save(any(UserProfileDoc.class))).thenAnswer(inv -> {
            UserProfileDoc p = inv.getArgument(0);
            profiles.clear();
            profiles.add(p);
            return p;
        });

        BookMongoRepository bookRepo = mock(BookMongoRepository.class);
        when(bookRepo.findByStatus("PUBLISHED")).thenReturn(List.of(bookWithoutContent, bookWithContent));

        BookContentVersionMongoRepository versionRepo = mock(BookContentVersionMongoRepository.class);
        when(versionRepo.findByBookIdAndActiveTrue("b-1")).thenReturn(Optional.empty());
        when(versionRepo.findByBookIdAndActiveTrue("b-2")).thenReturn(Optional.of(activeVersion));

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
        PlayReviewAccountService service = new PlayReviewAccountService(
            userRepo, profileRepo, bookRepo, versionRepo, entitlementRepo, entitlementService
        );

        assertThat(service.isReviewerEmail("REVIEWER@PATHOLOGYPRASUNA.COM")).isTrue();
        service.verifyReviewerOtp("482910");
        assertThrows(AppException.class, () -> service.verifyReviewerOtp("000000"));

        UserDoc seeded = service.ensureReviewerUserAndEntitlements();
        assertThat(seeded).isNotNull();
        assertThat(seeded.isEmailVerified()).isTrue();
        assertThat(profiles).hasSize(1);
        assertThat(profiles.get(0).isProfileCompleted()).isTrue();
        assertThat(profiles.get(0).getFullName()).isEqualTo("Google Play Reviewer");
        assertThat(entitlements).extracting(EntitlementDoc::getBookId).containsExactly("b-2", "b-1");
        assertThat(entitlements).allMatch(e -> "PLAY_REVIEW_DEMO".equals(e.getSourceType()));
    }
}
