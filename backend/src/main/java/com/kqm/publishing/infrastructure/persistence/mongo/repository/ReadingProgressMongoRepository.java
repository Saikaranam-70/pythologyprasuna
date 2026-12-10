package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.ReadingProgressDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;

public interface ReadingProgressMongoRepository extends MongoRepository<ReadingProgressDoc, String> {
    Optional<ReadingProgressDoc> findByUserIdAndBookId(String userId, String bookId);
    List<ReadingProgressDoc> findByUserIdOrderByLastReadAtDesc(String userId);
}
