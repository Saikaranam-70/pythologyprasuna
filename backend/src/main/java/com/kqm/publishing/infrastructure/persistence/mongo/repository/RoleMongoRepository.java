package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.RoleDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;

public interface RoleMongoRepository extends MongoRepository<RoleDoc, String> {
    Optional<RoleDoc> findByCode(String code);
}
