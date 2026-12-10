package com.kqm.publishing.module.reading.controller;

import com.kqm.publishing.common.api.ApiResponse;
import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.common.security.AuthenticatedPrincipal;
import com.kqm.publishing.infrastructure.persistence.mongo.document.BookmarkDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.NoteDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.ReadingProgressDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookmarkMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.NoteMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.ReadingProgressMongoRepository;
import com.kqm.publishing.module.entitlements.service.EntitlementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reading")
public class ReadingController {
    private final ReadingProgressMongoRepository progressRepo;
    private final BookmarkMongoRepository bookmarkRepo;
    private final NoteMongoRepository noteRepo;
    private final EntitlementService entitlementService;

    public ReadingController(
        ReadingProgressMongoRepository progressRepo,
        BookmarkMongoRepository bookmarkRepo,
        NoteMongoRepository noteRepo,
        EntitlementService entitlementService
    ) {
        this.progressRepo = progressRepo;
        this.bookmarkRepo = bookmarkRepo;
        this.noteRepo = noteRepo;
        this.entitlementService = entitlementService;
    }

    public record SyncProgressRequest(
        String currentLocation,
        int currentPage,
        int totalPages,
        double percentComplete,
        long addedReadingSeconds
    ) {}

    public record CreateBookmarkRequest(@NotBlank String location, String label, String excerpt) {}
    public record CreateNoteRequest(@NotBlank String location, String selectedText, String highlightColor, @NotBlank String noteText) {}

    @GetMapping("/history")
    public ApiResponse<List<ReadingProgressDoc>> history(@AuthenticationPrincipal AuthenticatedPrincipal principal) {
        return ApiResponse.ok(progressRepo.findByUserIdOrderByLastReadAtDesc(principal.userId()));
    }

    @GetMapping("/{bookId}/progress")
    public ApiResponse<ReadingProgressDoc> getProgress(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String bookId
    ) {
        ensureEntitled(principal.userId(), bookId);
        return ApiResponse.ok(progressRepo.findByUserIdAndBookId(principal.userId(), bookId).orElse(null));
    }

    @PutMapping("/{bookId}/progress")
    public ApiResponse<ReadingProgressDoc> syncProgress(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String bookId,
        @Valid @RequestBody SyncProgressRequest req
    ) {
        ensureEntitled(principal.userId(), bookId);
        ReadingProgressDoc doc = progressRepo.findByUserIdAndBookId(principal.userId(), bookId).orElseGet(() -> {
            ReadingProgressDoc created = new ReadingProgressDoc();
            created.setUserId(principal.userId());
            created.setBookId(bookId);
            return created;
        });
        doc.setCurrentLocation(req.currentLocation());
        doc.setCurrentPage(req.currentPage());
        doc.setTotalPages(req.totalPages());
        doc.setPercentComplete(Math.max(0.0, Math.min(100.0, req.percentComplete())));
        doc.setTotalReadingSeconds(doc.getTotalReadingSeconds() + Math.max(0, req.addedReadingSeconds()));
        doc.setLastDeviceId(principal.deviceId());
        doc.setLastReadAt(Instant.now());
        doc.setUpdatedAt(Instant.now());
        return ApiResponse.ok(progressRepo.save(doc));
    }

    @GetMapping("/{bookId}/bookmarks")
    public ApiResponse<List<BookmarkDoc>> listBookmarks(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String bookId
    ) {
        ensureEntitled(principal.userId(), bookId);
        return ApiResponse.ok(bookmarkRepo.findByUserIdAndBookIdOrderByCreatedAtDesc(principal.userId(), bookId));
    }

    @PostMapping("/{bookId}/bookmarks")
    public ApiResponse<BookmarkDoc> addBookmark(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String bookId,
        @Valid @RequestBody CreateBookmarkRequest req
    ) {
        ensureEntitled(principal.userId(), bookId);
        BookmarkDoc doc = new BookmarkDoc();
        doc.setUserId(principal.userId());
        doc.setBookId(bookId);
        doc.setLocation(req.location());
        doc.setLabel(req.label());
        doc.setExcerpt(req.excerpt());
        return ApiResponse.ok(bookmarkRepo.save(doc));
    }

    @DeleteMapping("/{bookId}/bookmarks/{bookmarkId}")
    public ApiResponse<Map<String, Boolean>> deleteBookmark(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String bookId,
        @PathVariable String bookmarkId
    ) {
        bookmarkRepo.deleteByIdAndUserId(bookmarkId, principal.userId());
        return ApiResponse.ok(Map.of("deleted", true));
    }

    @GetMapping("/{bookId}/notes")
    public ApiResponse<List<NoteDoc>> listNotes(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String bookId
    ) {
        ensureEntitled(principal.userId(), bookId);
        return ApiResponse.ok(noteRepo.findByUserIdAndBookIdOrderByCreatedAtDesc(principal.userId(), bookId));
    }

    @PostMapping("/{bookId}/notes")
    public ApiResponse<NoteDoc> addNote(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String bookId,
        @Valid @RequestBody CreateNoteRequest req
    ) {
        ensureEntitled(principal.userId(), bookId);
        NoteDoc doc = new NoteDoc();
        doc.setUserId(principal.userId());
        doc.setBookId(bookId);
        doc.setLocation(req.location());
        doc.setSelectedText(req.selectedText());
        if (req.highlightColor() != null) doc.setHighlightColor(req.highlightColor());
        doc.setNoteText(req.noteText());
        return ApiResponse.ok(noteRepo.save(doc));
    }

    @DeleteMapping("/{bookId}/notes/{noteId}")
    public ApiResponse<Map<String, Boolean>> deleteNote(
        @AuthenticationPrincipal AuthenticatedPrincipal principal,
        @PathVariable String bookId,
        @PathVariable String noteId
    ) {
        noteRepo.deleteByIdAndUserId(noteId, principal.userId());
        return ApiResponse.ok(Map.of("deleted", true));
    }

    private void ensureEntitled(String userId, String bookId) {
        if (!entitlementService.hasActiveEntitlement(userId, bookId)) {
            throw AppException.forbidden("NO_ENTITLEMENT", "Active purchase entitlement required.");
        }
    }
}
