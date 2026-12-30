package com.kqm.publishing.module.reviews.controller;

import com.kqm.publishing.common.api.ApiResponse;
import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.common.security.AuthenticatedPrincipal;
import com.kqm.publishing.infrastructure.persistence.mongo.document.BookDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.ReviewDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.UserProfileDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.ReadingProgressMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.ReviewMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.UserProfileMongoRepository;
import com.kqm.publishing.module.entitlements.service.EntitlementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reviews")
public class ReviewController {
    @org.springframework.beans.factory.annotation.Autowired
    private org.springframework.data.mongodb.core.MongoTemplate mongo;

    @org.springframework.data.mongodb.core.mapping.Document("blocked_reviewers")
    public record Block(@org.springframework.data.annotation.Id String id, String userId, String authorId) {}

    private final ReviewMongoRepository reviewRepo;
    private final EntitlementService entitlementService;
    private final UserProfileMongoRepository profileRepo;
    private final BookMongoRepository bookRepo;
    private final ReadingProgressMongoRepository progressRepo;

    public ReviewController(
        ReviewMongoRepository reviewRepo,
        EntitlementService entitlementService,
        UserProfileMongoRepository profileRepo,
        BookMongoRepository bookRepo,
        ReadingProgressMongoRepository progressRepo
    ) {
        this.reviewRepo = reviewRepo;
        this.entitlementService = entitlementService;
        this.profileRepo = profileRepo;
        this.bookRepo = bookRepo;
        this.progressRepo = progressRepo;
    }

    public record SubmitReviewRequest(
        @NotBlank String bookId,
        @Min(1) @Max(5) int rating,
        @NotBlank String title,
        @NotBlank String body
    ) {}

    @GetMapping("/book/{bookId}")
    public ApiResponse<List<ReviewDoc>> forBook(@PathVariable String bookId, @AuthenticationPrincipal AuthenticatedPrincipal principal) {
        var reviews = reviewRepo.findByBookIdAndModerationStatusOrderByCreatedAtDesc(bookId, "APPROVED");
        return ApiResponse.ok(visible(reviews, principal));
    }

    private List<ReviewDoc> visible(List<ReviewDoc> reviews, AuthenticatedPrincipal principal) {
        if (principal == null) return reviews;
        var blocks = mongo.find(org.springframework.data.mongodb.core.query.Query.query(
            org.springframework.data.mongodb.core.query.Criteria.where("userId").is(principal.userId())), Block.class);
        var hidden = blocks.stream().map(Block::authorId).collect(java.util.stream.Collectors.toSet());
        return reviews.stream().filter(r -> !hidden.contains(r.getUserId())).toList();
    }

    @PostMapping("/{reviewId}/block")
    public ApiResponse<Map<String, Boolean>> block(@PathVariable String reviewId,
            @AuthenticationPrincipal AuthenticatedPrincipal principal) {
        ReviewDoc doc = reviewRepo.findById(reviewId)
            .orElseThrow(() -> AppException.notFound("REVIEW_NOT_FOUND", "Review not found."));
        if (principal.userId().equals(doc.getUserId()) || !"APPROVED".equals(doc.getModerationStatus())) {
            throw AppException.forbidden("BLOCK_UNAVAILABLE", "Only other published reviewers can be blocked.");
        }
        mongo.save(new Block(principal.userId() + ":" + doc.getUserId(), principal.userId(), doc.getUserId()));
        return ApiResponse.ok(Map.of("blocked", true));
    }

    @GetMapping("/recent-verified")
    public ApiResponse<List<ReviewDoc>> recentVerified(@AuthenticationPrincipal AuthenticatedPrincipal principal) {
        List<ReviewDoc> recent = reviewRepo.findTop10ByModerationStatusOrderByCreatedAtDesc("APPROVED");
        for (ReviewDoc rev : recent) {
            if ((rev.getBookTitle() == null || rev.getBookTitle().isBlank()) && rev.getBookId() != null) {
                bookRepo.findById(rev.getBookId()).ifPresent(b -> {
                    rev.setBookTitle(b.getTitle());
                    rev.setBookSlug(b.getSlug());
                });
            }
        }
        return ApiResponse.ok(visible(recent, principal));
    }

    @PostMapping
    public ApiResponse<ReviewDoc> submit(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @Valid @RequestBody SubmitReviewRequest req
    ) {
        BookDoc book = bookRepo.findById(req.bookId())
            .orElseThrow(() -> AppException.notFound("BOOK_NOT_FOUND", "Book not found."));

        // Strictly verify BOTH purchase entitlement AND actual reading usage in JSS
        if (!entitlementService.hasActiveEntitlement(principal.userId(), req.bookId())) {
            throw AppException.forbidden(
                "REVIEW_PURCHASE_REQUIRED",
                "Only readers who purchased this book can submit a rating or review."
            );
        }
        boolean hasOpenedAndUsed = progressRepo.findByUserIdAndBookId(principal.userId(), req.bookId())
            .map(p -> p.getCurrentPage() >= 1 || p.getPercentComplete() > 0 || p.getTotalReadingSeconds() > 0)
            .orElse(false);
        if (!hasOpenedAndUsed) {
            throw AppException.forbidden(
                "REVIEW_USAGE_REQUIRED",
                "Please open and start reading this book in your JSS Library before rating or reviewing."
            );
        }

        boolean verifiedPurchase = !entitlementService.isReviewEntitlement(principal.userId(), req.bookId());

        String reviewerName = profileRepo.findByUserId(principal.userId())
            .map(UserProfileDoc::getFullName)
            .filter(name -> name != null && !name.isBlank())
            .orElse("JSS Reader");

        ReviewDoc doc = reviewRepo.findByBookIdAndUserId(req.bookId(), principal.userId())
            .orElseGet(ReviewDoc::new);
        doc.setBookId(req.bookId());
        doc.setBookTitle(book.getTitle());
        doc.setBookSlug(book.getSlug());
        doc.setUserId(principal.userId());
        doc.setReviewerName(reviewerName);
        doc.setVerifiedPurchase(verifiedPurchase);
        doc.setRating(req.rating());
        doc.setTitle(req.title().trim());
        doc.setBody(req.body().trim());
        doc.setModerationStatus("PENDING");
        doc.setUpdatedAt(Instant.now());
        ReviewDoc saved = reviewRepo.save(doc);

        List<ReviewDoc> approved = reviewRepo.findByBookIdAndModerationStatusOrderByCreatedAtDesc(req.bookId(), "APPROVED");
        int count = approved.size();
        double avg = count > 0
            ? approved.stream().mapToInt(ReviewDoc::getRating).average().orElse(0.0)
            : 0.0;
        book.setReviewCount(count);
        book.setRatingAvg(Math.round(avg * 10.0) / 10.0);
        book.setUpdatedAt(Instant.now());
        bookRepo.save(book);

        return ApiResponse.ok(saved);
    }

    @PostMapping("/{reviewId}/report")
    public ApiResponse<Map<String, Boolean>> report(@PathVariable String reviewId) {
        ReviewDoc doc = reviewRepo.findById(reviewId)
            .orElseThrow(() -> AppException.notFound("REVIEW_NOT_FOUND", "Review not found."));
        if (!"APPROVED".equals(doc.getModerationStatus())) {
            throw AppException.notFound("REVIEW_NOT_FOUND", "Published review not found.");
        }
        doc.setModerationStatus("FLAGGED");
        doc.setUpdatedAt(Instant.now());
        reviewRepo.save(doc);
        bookRepo.findById(doc.getBookId()).ifPresent(book -> {
            var approved = reviewRepo.findByBookIdAndModerationStatusOrderByCreatedAtDesc(book.getId(), "APPROVED");
            book.setReviewCount(approved.size());
            book.setRatingAvg(Math.round(approved.stream().mapToInt(ReviewDoc::getRating).average().orElse(0) * 10) / 10.0);
            bookRepo.save(book);
        });
        return ApiResponse.ok(Map.of("reported", true));
    }
}
