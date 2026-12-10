package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.PaymentWebhookEventDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;

public interface PaymentWebhookEventMongoRepository extends MongoRepository<PaymentWebhookEventDoc, String> {
    Optional<PaymentWebhookEventDoc> findByEventId(String eventId);
}
