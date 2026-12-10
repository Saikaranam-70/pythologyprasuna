package com.kqm.publishing.module.audit.service;

import com.kqm.publishing.infrastructure.persistence.mongo.document.AuditLogDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.AuditLogMongoRepository;
import org.springframework.stereotype.Service;

@Service
public class AuditService {
    private final AuditLogMongoRepository auditRepo;

    public AuditService(AuditLogMongoRepository auditRepo) {
        this.auditRepo = auditRepo;
    }

    public void record(
        String actorType,
        String actorId,
        String actorIp,
        String action,
        String resourceType,
        String resourceId,
        String summary
    ) {
        AuditLogDoc log = new AuditLogDoc();
        log.setActorType(actorType);
        log.setActorId(actorId);
        log.setActorIp(actorIp);
        log.setAction(action);
        log.setResourceType(resourceType);
        log.setResourceId(resourceId);
        log.setSummary(summary);
        auditRepo.save(log);
    }
}
