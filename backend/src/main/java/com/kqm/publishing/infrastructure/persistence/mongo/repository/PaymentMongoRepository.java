package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.PaymentDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;

public interface PaymentMongoRepository extends MongoRepository<PaymentDoc, String> {
    Optional<PaymentDoc> findByOrderId(String orderId);
    Optional<PaymentDoc> findByRazorpayOrderId(String razorpayOrderId);
    Optional<PaymentDoc> findByIdempotencyKey(String idempotencyKey);
    long countByStatus(String status);
}
