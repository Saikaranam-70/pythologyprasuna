package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.BookmarkDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface BookmarkMongoRepository extends MongoRepository<BookmarkDoc, String> {
    List<BookmarkDoc> findByUserIdAndBookIdOrderByCreatedAtDesc(String userId, String bookId);
    void deleteByIdAndUserId(String id, String userId);
}
