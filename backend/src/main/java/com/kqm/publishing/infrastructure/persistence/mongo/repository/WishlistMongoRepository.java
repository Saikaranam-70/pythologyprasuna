package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.WishlistDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface WishlistMongoRepository extends MongoRepository<WishlistDoc, String> {
    List<WishlistDoc> findByUserIdOrderByAddedAtDesc(String userId);
    boolean existsByUserIdAndBookId(String userId, String bookId);
    void deleteByUserIdAndBookId(String userId, String bookId);
}
