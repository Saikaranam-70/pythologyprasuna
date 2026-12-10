package com.kqm.publishing.infrastructure.persistence.mongo.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Document(collection = "app_settings")
public class AppSettingDoc {
    @Id
    private String id = UUID.randomUUID().toString();
    @Indexed(unique = true)
    private String settingKey;
    private Map<String, Object> value = Map.of();
    private String updatedByAdminId;
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSettingKey() { return settingKey; }
    public void setSettingKey(String settingKey) { this.settingKey = settingKey; }
    public Map<String, Object> getValue() { return value; }
    public void setValue(Map<String, Object> value) { this.value = value; }
    public String getUpdatedByAdminId() { return updatedByAdminId; }
    public void setUpdatedByAdminId(String updatedByAdminId) { this.updatedByAdminId = updatedByAdminId; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
