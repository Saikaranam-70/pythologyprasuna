package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.AuthorDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;

public interface AuthorMongoRepository extends MongoRepository<AuthorDoc, String> {
    Optional<AuthorDoc> findBySlug(String slug);
}
