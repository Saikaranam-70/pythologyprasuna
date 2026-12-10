package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.ReviewDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;

public interface ReviewMongoRepository extends MongoRepository<ReviewDoc, String> {
    Optional<ReviewDoc> findByBookIdAndUserId(String bookId, String userId);
    List<ReviewDoc> findByBookIdAndModerationStatusOrderByCreatedAtDesc(String bookId, String moderationStatus);
    List<ReviewDoc> findByModerationStatusOrderByCreatedAtDesc(String moderationStatus);
    List<ReviewDoc> findTop10ByModerationStatusOrderByCreatedAtDesc(String moderationStatus);
}
