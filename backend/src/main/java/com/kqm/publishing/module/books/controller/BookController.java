package com.kqm.publishing.module.books.controller;

import com.kqm.publishing.common.api.ApiResponse;
import com.kqm.publishing.common.api.PagedResponse;
import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.module.books.service.BookCatalogService;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/books")
public class BookController {
    private final BookCatalogService catalogService;

    public BookController(BookCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public ApiResponse<PagedResponse<BookCatalogService.BookDto>> list(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) String author,
        @RequestParam(required = false) Long minPrice,
        @RequestParam(required = false) Long maxPrice,
        @RequestParam(required = false) Double minRating,
        @RequestParam(required = false) String sort,
        @RequestParam(required = false) Boolean featured,
        @RequestParam(required = false) Boolean bestseller,
        @RequestParam(required = false) Boolean newRelease,
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "12") int size
    ) {
        return ApiResponse.ok(catalogService.searchPublished(
            q, category, author, minPrice, maxPrice, minRating, sort, featured, bestseller, newRelease, page, size
        ));
    }

    @GetMapping("/suggestions")
    public ApiResponse<List<Map<String, String>>> suggestions(@RequestParam(defaultValue = "") String q) {
        return ApiResponse.ok(catalogService.suggestions(q));
    }

    @GetMapping("/covers/{fileName}")
    public ResponseEntity<Resource> serveCoverImage(@PathVariable String fileName) {
        if (fileName == null || fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            throw AppException.badRequest("INVALID_FILE_NAME", "Invalid cover filename.");
        }
        try {
            Path coversDir = Path.of("local-dev-storage", "covers").toAbsolutePath().normalize();
            Path target = coversDir.resolve(fileName).normalize();
            if (!target.startsWith(coversDir) || !Files.exists(target)) {
                throw AppException.notFound("COVER_NOT_FOUND", "Cover image not found.");
            }
            byte[] bytes = Files.readAllBytes(target);
            String lower = fileName.toLowerCase();
            MediaType type = lower.endsWith(".png")
                ? MediaType.IMAGE_PNG
                : lower.endsWith(".webp")
                    ? MediaType.parseMediaType("image/webp")
                    : MediaType.IMAGE_JPEG;
            return ResponseEntity.ok()
                .contentType(type)
                .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic())
                .body(new ByteArrayResource(bytes));
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw AppException.notFound("COVER_READ_ERROR", "Unable to read cover image.");
        }
    }

    @GetMapping("/{slug}")
    public ApiResponse<BookCatalogService.BookDto> detail(@PathVariable String slug) {
        return ApiResponse.ok(catalogService.getPublishedBySlug(slug));
    }
}
