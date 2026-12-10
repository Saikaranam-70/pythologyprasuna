package com.kqm.publishing.module.authors.controller;

import com.kqm.publishing.common.api.ApiResponse;
import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.infrastructure.persistence.mongo.document.AuthorDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.AuthorMongoRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/authors")
public class AuthorController {
    private final AuthorMongoRepository authorRepo;

    public AuthorController(AuthorMongoRepository authorRepo) {
        this.authorRepo = authorRepo;
    }

    @GetMapping
    public ApiResponse<List<AuthorDoc>> list() {
        return ApiResponse.ok(authorRepo.findAll());
    }

    @GetMapping("/{slug}")
    public ApiResponse<AuthorDoc> bySlug(@PathVariable String slug) {
        return ApiResponse.ok(authorRepo.findBySlug(slug)
            .orElseThrow(() -> AppException.notFound("AUTHOR_NOT_FOUND", "Author not found.")));
    }
}
