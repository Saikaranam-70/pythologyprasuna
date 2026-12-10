package com.kqm.publishing.module.categories.controller;

import com.kqm.publishing.common.api.ApiResponse;
import com.kqm.publishing.infrastructure.persistence.mongo.document.CategoryDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.BookMongoRepository;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.CategoryMongoRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {
    private final CategoryMongoRepository categoryRepo;
    private final BookMongoRepository bookRepo;

    public record PublicCategoryDto(
        String id,
        String slug,
        String name,
        String description,
        String seoDescription,
        String bannerUrl,
        long publishedBookCount,
        int displayOrder
    ) {}

    public CategoryController(CategoryMongoRepository categoryRepo, BookMongoRepository bookRepo) {
        this.categoryRepo = categoryRepo;
        this.bookRepo = bookRepo;
    }

    @GetMapping
    public ApiResponse<List<PublicCategoryDto>> listPublished() {
        List<CategoryDoc> active = categoryRepo.findByStatusOrderByDisplayOrderAsc("ACTIVE");
        List<PublicCategoryDto> result = active.stream()
            .map(cat -> new PublicCategoryDto(
                cat.getId(), cat.getSlug(), cat.getName(), cat.getDescription(),
                cat.getSeoDescription(), cat.getBannerUrl(),
                bookRepo.countByStatusAndCategoryIdsContaining("PUBLISHED", cat.getId()),
                cat.getDisplayOrder()
            ))
            .filter(dto -> dto.publishedBookCount() > 0)
            .toList();
        return ApiResponse.ok(result);
    }
}
