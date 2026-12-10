package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.BookDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface BookMongoRepository extends MongoRepository<BookDoc, String> {
    Optional<BookDoc> findBySlug(String slug);
    List<BookDoc> findByStatus(String status);
    List<BookDoc> findByStatusAndScheduledPublishAtBefore(String status, Instant now);
    long countByStatus(String status);
    long countByStatusAndCategoryIdsContaining(String status, String categoryId);
}
