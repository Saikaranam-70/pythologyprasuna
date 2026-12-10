package com.kqm.publishing.infrastructure.persistence.mongo;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.PartialIndexFilter;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.mongo.init-indexes", havingValue = "true", matchIfMissing = true)
public class MongoIndexInitializer {
    private static final Logger log = LoggerFactory.getLogger(MongoIndexInitializer.class);
    private final MongoTemplate mongoTemplate;

    public MongoIndexInitializer(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @PostConstruct
    public void ensurePartialUniqueIndexes() {
        try {
            // Enforce: ONE ACCOUNT = ONE ACTIVE MOBILE DEVICE
            mongoTemplate.indexOps("device_registrations").ensureIndex(
                new Index()
                    .on("userId", Sort.Direction.ASC)
                    .unique()
                    .named("uq_active_device_per_user")
                    .partial(PartialIndexFilter.of(Criteria.where("status").is("ACTIVE")))
            );

            // Enforce: One ACTIVE entitlement per (userId, bookId)
            mongoTemplate.indexOps("entitlements").ensureIndex(
                new Index()
                    .on("userId", Sort.Direction.ASC)
                    .on("bookId", Sort.Direction.ASC)
                    .unique()
                    .named("uq_active_entitlement_per_user_book")
                    .partial(PartialIndexFilter.of(Criteria.where("status").is("ACTIVE")))
            );
        } catch (Exception ex) {
            log.warn("Deferred MongoDB partial index creation (database may be offline): {}", ex.getMessage());
        }
    }
}
