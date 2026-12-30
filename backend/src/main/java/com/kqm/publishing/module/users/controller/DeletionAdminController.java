package com.kqm.publishing.module.users.controller;

import com.kqm.publishing.common.api.ApiResponse;
import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.infrastructure.persistence.mongo.document.*;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

@RestController
@RequestMapping("/api/v1/admin/customers/{id}")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMINISTRATOR')")
public class DeletionAdminController {
    private final MongoTemplate mongo;
    private final UserMongoRepository users;
    private final BookMongoRepository books;
    private final ReviewMongoRepository reviews;

    public DeletionAdminController(MongoTemplate mongo, UserMongoRepository users,
            BookMongoRepository books, ReviewMongoRepository reviews) {
        this.mongo = mongo;
        this.users = users;
        this.books = books;
        this.reviews = reviews;
    }

    @PostMapping("/deletion/{action}")
    public ApiResponse<Map<String, Boolean>> process(@PathVariable String id, @PathVariable String action,
            @RequestBody Map<String,String> confirmation) {
        var user = users.findById(id).orElseThrow(() -> AppException.notFound("NO_USER", "Unknown account."));
        if (!user.getEmail().equalsIgnoreCase(confirmation.get("email")) || !"yes".equals(confirmation.get("verified"))) {
            throw AppException.forbidden("VERIFY_OWNER", "Verify the request and account email first.");
        }
        if ("request".equals(action) && user.getDeletionRequestedAt() == null) {
            user.setDeletionRequestedAt(Instant.now());
            users.save(user);
            return ApiResponse.ok(Map.of("queued", true));
        }
        if (!"complete".equals(action) || user.getDeletionRequestedAt() == null) {
            throw AppException.conflict("NO_REQUEST", "A pending request is required.");
        }
        // Leave an interrupted deletion pending and locked so the administrator can retry.
        user.setStatus("DELETING");
        users.save(user);
        var owned = query(where("userId").is(id));
        var affected = mongo.find(owned, ReviewDoc.class).stream().map(ReviewDoc::getBookId).distinct().toList();
        for (String collection : List.of("device_registrations", "device_replacement_requests", "reading_progress",
                "user_profiles", "notes", "bookmarks", "wishlists", "entitlements", "reviews", "blocked_reviewers")) {
            mongo.remove(owned, collection);
        }
        mongo.remove(query(where("authorId").is(id)), "blocked_reviewers");
        mongo.remove(query(where("recipientId").in(id, user.getEmail())), "notifications");
        mongo.remove(query(where("actorType").is("USER").and("actorId").is(id)), "audit_logs");
        for (String bookId : affected) {
            books.findById(bookId).ifPresent(book -> {
                var remaining = reviews.findByBookIdAndModerationStatusOrderByCreatedAtDesc(bookId, "APPROVED");
                book.setReviewCount(remaining.size());
                book.setRatingAvg(Math.round(remaining.stream().mapToInt(ReviewDoc::getRating).average().orElse(0)*10)/10.0);
                books.save(book);
            });
        }
        // Financial orders and payments have a separate retention obligation.
        users.deleteById(id);
        return ApiResponse.ok(Map.of("deleted", true));
    }
}
