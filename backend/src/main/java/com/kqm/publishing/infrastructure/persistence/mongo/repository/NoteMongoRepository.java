package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.NoteDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface NoteMongoRepository extends MongoRepository<NoteDoc, String> {
    List<NoteDoc> findByUserIdAndBookIdOrderByCreatedAtDesc(String userId, String bookId);
    void deleteByIdAndUserId(String id, String userId);
}
