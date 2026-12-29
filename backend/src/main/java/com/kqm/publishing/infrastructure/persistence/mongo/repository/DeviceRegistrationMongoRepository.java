package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.DeviceRegistrationDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;

public interface DeviceRegistrationMongoRepository extends MongoRepository<DeviceRegistrationDoc, String> {
    Optional<DeviceRegistrationDoc> findByUserIdAndStatus(String userId, String status);
    List<DeviceRegistrationDoc> findAllByUserIdAndStatusOrderByLastSeenAtDesc(String userId, String status);
    Optional<DeviceRegistrationDoc> findByUserIdAndInstallationIdHash(String userId, String installationIdHash);
    List<DeviceRegistrationDoc> findByUserIdOrderByCreatedAtDesc(String userId);
}
