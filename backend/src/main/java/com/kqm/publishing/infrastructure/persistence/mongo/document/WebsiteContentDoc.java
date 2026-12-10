package com.kqm.publishing.infrastructure.persistence.mongo.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Document(collection = "website_content")
public class WebsiteContentDoc {
    @Id
    private String id = UUID.randomUUID().toString();
    @Indexed(unique = true)
    private String sectionKey;
    private Map<String, Object> content = Map.of();
    private boolean published = true;
    private String updatedByAdminId;
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSectionKey() { return sectionKey; }
    public void setSectionKey(String sectionKey) { this.sectionKey = sectionKey; }
    public Map<String, Object> getContent() { return content; }
    public void setContent(Map<String, Object> content) { this.content = content; }
    public boolean isPublished() { return published; }
    public void setPublished(boolean published) { this.published = published; }
    public String getUpdatedByAdminId() { return updatedByAdminId; }
    public void setUpdatedByAdminId(String updatedByAdminId) { this.updatedByAdminId = updatedByAdminId; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
