package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.AuditLogDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface AuditLogMongoRepository extends MongoRepository<AuditLogDoc, String> {
    List<AuditLogDoc> findTop100ByOrderByCreatedAtDesc();
    List<AuditLogDoc> findByActorIdOrderByCreatedAtDesc(String actorId);
}
