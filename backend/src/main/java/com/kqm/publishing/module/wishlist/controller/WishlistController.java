package com.kqm.publishing.module.wishlist.controller;

import com.kqm.publishing.common.api.ApiResponse;
import com.kqm.publishing.common.security.AuthenticatedPrincipal;
import com.kqm.publishing.infrastructure.persistence.mongo.document.WishlistDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.WishlistMongoRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/users/me/wishlist")
public class WishlistController {
    private final WishlistMongoRepository wishlistRepo;

    public WishlistController(WishlistMongoRepository wishlistRepo) {
        this.wishlistRepo = wishlistRepo;
    }

    @GetMapping
    public ApiResponse<List<WishlistDoc>> list(@AuthenticationPrincipal AuthenticatedPrincipal principal) {
        return ApiResponse.ok(wishlistRepo.findByUserIdOrderByAddedAtDesc(principal.userId()));
    }

    @PostMapping("/{bookId}")
    public ApiResponse<Map<String, Boolean>> add(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String bookId
    ) {
        if (!wishlistRepo.existsByUserIdAndBookId(principal.userId(), bookId)) {
            WishlistDoc doc = new WishlistDoc();
            doc.setUserId(principal.userId());
            doc.setBookId(bookId);
            wishlistRepo.save(doc);
        }
        return ApiResponse.ok(Map.of("wishlisted", true));
    }

    @DeleteMapping("/{bookId}")
    public ApiResponse<Map<String, Boolean>> remove(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String bookId
    ) {
        wishlistRepo.deleteByUserIdAndBookId(principal.userId(), bookId);
        return ApiResponse.ok(Map.of("wishlisted", false));
    }
}
