package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.CategoryDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;

public interface CategoryMongoRepository extends MongoRepository<CategoryDoc, String> {
    Optional<CategoryDoc> findBySlug(String slug);
    List<CategoryDoc> findByStatusOrderByDisplayOrderAsc(String status);
}
