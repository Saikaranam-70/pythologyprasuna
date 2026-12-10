package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.AdminDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;

public interface AdminMongoRepository extends MongoRepository<AdminDoc, String> {
    Optional<AdminDoc> findByEmailIgnoreCase(String email);
}
