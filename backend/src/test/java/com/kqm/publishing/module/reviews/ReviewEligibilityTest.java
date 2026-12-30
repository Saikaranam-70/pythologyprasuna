package com.kqm.publishing.module.reviews;

import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.common.security.AuthenticatedPrincipal;
import com.kqm.publishing.infrastructure.persistence.mongo.document.BookDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.ReadingProgressDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.ReviewDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.UserProfileDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.ReadingProgressMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.ReviewMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.UserProfileMongoRepository;
import com.kqm.publishing.module.entitlements.service.EntitlementService;
import com.kqm.publishing.module.reviews.controller.ReviewController;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReviewEligibilityTest {

    @Test
    void rejectsReviewWhenUserHasNotPurchasedBook() {
        ReviewMongoRepository reviewRepo = mock(ReviewMongoRepository.class);
        EntitlementService entitlementService = mock(EntitlementService.class);
        UserProfileMongoRepository profileRepo = mock(UserProfileMongoRepository.class);
        BookMongoRepository bookRepo = mock(BookMongoRepository.class);
        ReadingProgressMongoRepository progressRepo = mock(ReadingProgressMongoRepository.class);

        BookDoc book = new BookDoc();
        book.setId("b1");
        book.setTitle("General Pathology");
        when(bookRepo.findById("b1")).thenReturn(Optional.of(book));
        when(entitlementService.hasActiveEntitlement("u1", "b1")).thenReturn(false);

        ReviewController controller = new ReviewController(reviewRepo, entitlementService, profileRepo, bookRepo, progressRepo);
        AuthenticatedPrincipal principal = new AuthenticatedPrincipal("u1", "reader@example.com", "CUSTOMER", "d1", List.of("ROLE_USER"));

        AppException ex = assertThrows(AppException.class, () ->
            controller.submit(principal, new ReviewController.SubmitReviewRequest("b1", 5, "Great", "Helpful book."))
        );
        assertEquals("REVIEW_PURCHASE_REQUIRED", ex.getCode());
    }

    @Test
    void rejectsReviewWhenBuyerHasNotOpenedOrReadBook() {
        ReviewMongoRepository reviewRepo = mock(ReviewMongoRepository.class);
        EntitlementService entitlementService = mock(EntitlementService.class);
        UserProfileMongoRepository profileRepo = mock(UserProfileMongoRepository.class);
        BookMongoRepository bookRepo = mock(BookMongoRepository.class);
        ReadingProgressMongoRepository progressRepo = mock(ReadingProgressMongoRepository.class);

        BookDoc book = new BookDoc();
        book.setId("b1");
        book.setTitle("General Pathology");
        when(bookRepo.findById("b1")).thenReturn(Optional.of(book));
        when(entitlementService.hasActiveEntitlement("u1", "b1")).thenReturn(true);
        when(progressRepo.findByUserIdAndBookId("u1", "b1")).thenReturn(Optional.empty());

        ReviewController controller = new ReviewController(reviewRepo, entitlementService, profileRepo, bookRepo, progressRepo);
        AuthenticatedPrincipal principal = new AuthenticatedPrincipal("u1", "reader@example.com", "CUSTOMER", "d1", List.of("ROLE_USER"));

        AppException ex = assertThrows(AppException.class, () ->
            controller.submit(principal, new ReviewController.SubmitReviewRequest("b1", 5, "Great", "Helpful book."))
        );
        assertEquals("REVIEW_USAGE_REQUIRED", ex.getCode());
    }

    @Test
    void approvesReviewAndUpdatesRatingWhenUserBoughtAndReadBook() {
        ReviewMongoRepository reviewRepo = mock(ReviewMongoRepository.class);
        EntitlementService entitlementService = mock(EntitlementService.class);
        UserProfileMongoRepository profileRepo = mock(UserProfileMongoRepository.class);
        BookMongoRepository bookRepo = mock(BookMongoRepository.class);
        ReadingProgressMongoRepository progressRepo = mock(ReadingProgressMongoRepository.class);

        BookDoc book = new BookDoc();
        book.setId("b1");
        book.setSlug("general-pathology");
        book.setTitle("General Pathology");
        when(bookRepo.findById("b1")).thenReturn(Optional.of(book));
        when(bookRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(entitlementService.hasActiveEntitlement("u1", "b1")).thenReturn(true);

        ReadingProgressDoc prog = new ReadingProgressDoc();
        prog.setUserId("u1");
        prog.setBookId("b1");
        prog.setCurrentPage(2);
        when(progressRepo.findByUserIdAndBookId("u1", "b1")).thenReturn(Optional.of(prog));

        UserProfileDoc profile = new UserProfileDoc();
        profile.setUserId("u1");
        profile.setFullName("Dr. Ananya");
        when(profileRepo.findByUserId("u1")).thenReturn(Optional.of(profile));
        when(reviewRepo.findByBookIdAndUserId("b1", "u1")).thenReturn(Optional.empty());
        when(reviewRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(reviewRepo.findByBookIdAndModerationStatusOrderByCreatedAtDesc("b1", "APPROVED"))
            .thenAnswer(inv -> {
                ReviewDoc r = new ReviewDoc();
                r.setRating(4);
                return List.of(r);
            });

        ReviewController controller = new ReviewController(reviewRepo, entitlementService, profileRepo, bookRepo, progressRepo);
        AuthenticatedPrincipal principal = new AuthenticatedPrincipal("u1", "reader@example.com", "CUSTOMER", "d1", List.of("ROLE_USER"));

        var response = controller.submit(principal, new ReviewController.SubmitReviewRequest("b1", 4, "Clear notes", "Very useful."));
        assertTrue(response.success());
        assertNotNull(response.data());
        assertTrue(response.data().isVerifiedPurchase());
        assertEquals("PENDING", response.data().getModerationStatus());
        assertEquals(4.0, book.getRatingAvg());
        assertEquals(1, book.getReviewCount());
    }
    @Test
    void reportedReviewGoesToModeration() {
        ReviewMongoRepository repo = mock(ReviewMongoRepository.class);
        ReviewDoc doc = new ReviewDoc();
        doc.setBookId("book");
        doc.setModerationStatus("APPROVED");
        when(repo.findById("r")).thenReturn(Optional.of(doc));
        var controller = new ReviewController(repo,null,null,mock(BookMongoRepository.class),null);
        assertTrue(controller.report("r").success());
        assertEquals("FLAGGED",doc.getModerationStatus());
    }
}
