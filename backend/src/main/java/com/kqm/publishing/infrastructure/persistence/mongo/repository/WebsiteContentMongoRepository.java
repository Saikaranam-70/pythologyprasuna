package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.WebsiteContentDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;

public interface WebsiteContentMongoRepository extends MongoRepository<WebsiteContentDoc, String> {
    Optional<WebsiteContentDoc> findBySectionKey(String sectionKey);
}
