package com.kqm.publishing.infrastructure.persistence.mongo.repository;

import com.kqm.publishing.infrastructure.persistence.mongo.document.NotificationDoc;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface NotificationMongoRepository extends MongoRepository<NotificationDoc, String> {
    List<NotificationDoc> findByRecipientIdOrderByCreatedAtDesc(String recipientId);
    List<NotificationDoc> findTop50ByRecipientIdInOrderByCreatedAtDesc(List<String> recipientIds);
    List<NotificationDoc> findTop50ByRecipientIdInAndChannelOrderByCreatedAtDesc(List<String> recipientIds, String channel);
    long countByRecipientId(String recipientId);
}
