package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.AppSettingDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;

public interface AppSettingMongoRepository extends MongoRepository<AppSettingDoc, String> {
    Optional<AppSettingDoc> findBySettingKey(String settingKey);
}
