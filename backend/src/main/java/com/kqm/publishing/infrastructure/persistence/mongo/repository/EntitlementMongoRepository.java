package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.EntitlementDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;

public interface EntitlementMongoRepository extends MongoRepository<EntitlementDoc, String> {
    Optional<EntitlementDoc> findByUserIdAndBookIdAndStatus(String userId, String bookId, String status);
    List<EntitlementDoc> findByUserIdAndStatus(String userId, String status);
    List<EntitlementDoc> findBySourceOrderId(String sourceOrderId);
}
