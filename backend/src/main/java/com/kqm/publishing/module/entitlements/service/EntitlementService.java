package com.kqm.publishing.module.entitlements.service;

import com.kqm.publishing.infrastructure.persistence.mongo.document.EntitlementDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.document.OrderDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.EntitlementMongoRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class EntitlementService {
    private final EntitlementMongoRepository entitlementRepo;

    public EntitlementService(EntitlementMongoRepository entitlementRepo) {
        this.entitlementRepo = entitlementRepo;
    }

    public void grantForPaidOrder(OrderDoc order) {
        grantForPaidOrder(order, "WEBSITE_RAZORPAY");
    }

    public void grantForPaidOrder(OrderDoc order, String sourceType) {
        for (OrderDoc.OrderLineItem item : order.getItems()) {
            boolean alreadyActive = entitlementRepo
                .findByUserIdAndBookIdAndStatus(order.getUserId(), item.bookId(), "ACTIVE")
                .isPresent();
            if (!alreadyActive) {
                EntitlementDoc entitlement = new EntitlementDoc();
                entitlement.setUserId(order.getUserId());
                entitlement.setBookId(item.bookId());
                entitlement.setSourceOrderId(order.getId());
                entitlement.setSourceType(sourceType != null ? sourceType : "WEBSITE_RAZORPAY");
                entitlement.setStatus("ACTIVE");
                entitlement.setGrantedAt(Instant.now());
                entitlementRepo.save(entitlement);
            }
        }
    }

    public void revokeForOrder(String orderId, String reason) {
        List<EntitlementDoc> list = entitlementRepo.findBySourceOrderId(orderId);
        for (EntitlementDoc e : list) {
            if ("ACTIVE".equals(e.getStatus())) {
                e.setStatus("REVOKED");
                e.setRevokedAt(Instant.now());
                e.setRevokedReason(reason);
                entitlementRepo.save(e);
            }
        }
    }

    public boolean hasActiveEntitlement(String userId, String bookId) {
        return entitlementRepo.findByUserIdAndBookIdAndStatus(userId, bookId, "ACTIVE").isPresent();
    }

    public boolean isReviewEntitlement(String userId, String bookId) {
        return entitlementRepo.findByUserIdAndBookIdAndStatus(userId, bookId, "ACTIVE")
            .map(e -> "PLAY_REVIEW_PURCHASE".equals(e.getSourceType()) || "PLAY_REVIEW_DEMO".equals(e.getSourceType()))
            .orElse(false);
    }

    public List<EntitlementDoc> getUserActiveEntitlements(String userId) {
        return entitlementRepo.findByUserIdAndStatus(userId, "ACTIVE");
    }
}
