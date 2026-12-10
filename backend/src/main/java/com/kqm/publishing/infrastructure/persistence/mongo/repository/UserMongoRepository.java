package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.UserDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;

public interface UserMongoRepository extends MongoRepository<UserDoc, String> {
    Optional<UserDoc> findByEmailIgnoreCase(String email);
    long countByStatus(String status);
}
