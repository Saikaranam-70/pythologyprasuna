package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.BookContentVersionDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;

public interface BookContentVersionMongoRepository extends MongoRepository<BookContentVersionDoc, String> {
    List<BookContentVersionDoc> findByBookIdOrderByVersionNumberDesc(String bookId);
    Optional<BookContentVersionDoc> findByBookIdAndActiveTrue(String bookId);
}
