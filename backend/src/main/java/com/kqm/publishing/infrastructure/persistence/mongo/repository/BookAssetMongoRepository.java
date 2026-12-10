package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.BookAssetDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface BookAssetMongoRepository extends MongoRepository<BookAssetDoc, String> {
    List<BookAssetDoc> findByBookId(String bookId);
}
