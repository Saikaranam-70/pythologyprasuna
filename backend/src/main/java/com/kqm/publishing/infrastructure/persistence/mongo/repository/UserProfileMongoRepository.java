package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.UserProfileDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;

public interface UserProfileMongoRepository extends MongoRepository<UserProfileDoc, String> {
    Optional<UserProfileDoc> findByUserId(String userId);
}
