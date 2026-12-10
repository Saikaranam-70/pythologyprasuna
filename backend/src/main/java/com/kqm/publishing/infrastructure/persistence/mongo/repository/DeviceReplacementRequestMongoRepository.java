package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.DeviceReplacementRequestDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface DeviceReplacementRequestMongoRepository extends MongoRepository<DeviceReplacementRequestDoc, String> {
    List<DeviceReplacementRequestDoc> findByUserIdOrderByCreatedAtDesc(String userId);
    List<DeviceReplacementRequestDoc> findByStatusOrderByCreatedAtDesc(String status);
    long countByStatus(String status);
}
