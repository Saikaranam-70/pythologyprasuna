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

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlayReviewAccountTest {

    @Test
    void seedsReviewerAccountsWithReadableSamples() throws Exception {
        List<UserDoc> users = new ArrayList<>();
        List<UserProfileDoc> profiles = new ArrayList<>();
        List<EntitlementDoc> entitlements = new ArrayList<>();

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
        var books = new java.util.HashMap<String, BookDoc>();
        var versions = new java.util.HashMap<String, BookContentVersionDoc>();
        when(bookRepo.existsById(any())).thenAnswer(inv -> books.containsKey(inv.getArgument(0)));
        when(bookRepo.save(any(BookDoc.class))).thenAnswer(inv -> {
            BookDoc b = inv.getArgument(0);
            books.put(b.getId(), b);
            return b;
        });
        BookContentVersionMongoRepository versionRepo = mock(BookContentVersionMongoRepository.class);
        when(versionRepo.findById(any())).thenAnswer(inv -> java.util.Optional.ofNullable(versions.get(inv.getArgument(0))));
        when(versionRepo.save(any(BookContentVersionDoc.class))).thenAnswer(inv -> {
            BookContentVersionDoc v = inv.getArgument(0);
            versions.put(v.getId(), v);
            return v;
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
        PlayReviewAccountService service = new PlayReviewAccountService(
            userRepo, profileRepo, bookRepo, versionRepo, entitlementRepo, entitlementService
        );

        assertThat(service.isReviewerEmail("REVIEWER@PATHOLOGYPRASUNA.COM")).isTrue();
        assertThat(service.isReviewerEmail("playreview@pathologyprasuna.com")).isTrue();
        service.verifyReviewerOtp("482910");
        assertThrows(AppException.class, () -> service.verifyReviewerOtp("000000"));

        UserDoc primary = service.ensureReviewerUserAndEntitlements();
        assertThat(primary).isNotNull();
        assertThat(users).hasSize(2);
        service.ensureReviewerUserAndEntitlements();
        assertThat(books).hasSize(3);
        assertThat(versions).hasSize(3);
        assertThat(entitlements).hasSize(6);
        assertThat(entitlements).allMatch(e -> "PLAY_REVIEW_DEMO".equals(e.getSourceType()));
        for (BookContentVersionDoc version : versions.values()) {
            byte[] data = com.kqm.publishing.module.content.service.SampleEdition.read(version);
            try (var pdf = org.apache.pdfbox.Loader.loadPDF(data)) {
                assertThat(pdf.getNumberOfPages()).isEqualTo(version.getPageCount());
            }
        }
    }
}
