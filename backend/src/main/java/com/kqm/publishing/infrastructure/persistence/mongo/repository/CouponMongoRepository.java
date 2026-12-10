package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.CouponDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;

public interface CouponMongoRepository extends MongoRepository<CouponDoc, String> {
    Optional<CouponDoc> findByCodeIgnoreCase(String code);
}
