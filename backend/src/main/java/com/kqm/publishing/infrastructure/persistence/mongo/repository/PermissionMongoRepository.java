package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.PermissionDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;

public interface PermissionMongoRepository extends MongoRepository<PermissionDoc, String> {
    Optional<PermissionDoc> findByCode(String code);
}
