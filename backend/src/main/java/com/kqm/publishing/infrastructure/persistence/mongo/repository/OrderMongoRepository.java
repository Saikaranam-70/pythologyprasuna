package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.OrderDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;

public interface OrderMongoRepository extends MongoRepository<OrderDoc, String> {
    Optional<OrderDoc> findByOrderNumber(String orderNumber);
    List<OrderDoc> findByUserIdOrderByCreatedAtDesc(String userId);
    long countByStatus(String status);
}
