package com.kqm.publishing.infrastructure.persistence.mongo.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Document(collection = "user_profiles")
public class UserProfileDoc {
    @Id
    private String id = UUID.randomUUID().toString();
    @Indexed(unique = true)
    private String userId;
    private String fullName;
    private String phone;
    private String dateOfBirth;
    private String contactEmail;
    private String institutionOrRole;
    private boolean profileCompleted;
    private String country = "India";
    private String preferredLanguage = "English";
    private Map<String, Object> readingPreferences = Map.of(
        "theme", "LIGHT",
        "fontSize", 18,
        "lineSpacing", 1.5,
        "marginPreset", "STANDARD"
    );
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(String dateOfBirth) { this.dateOfBirth = dateOfBirth; }
    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }
    public String getInstitutionOrRole() { return institutionOrRole; }
    public void setInstitutionOrRole(String institutionOrRole) { this.institutionOrRole = institutionOrRole; }
    public boolean isProfileCompleted() { return profileCompleted; }
    public void setProfileCompleted(boolean profileCompleted) { this.profileCompleted = profileCompleted; }
    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }
    public String getPreferredLanguage() { return preferredLanguage; }
    public void setPreferredLanguage(String preferredLanguage) { this.preferredLanguage = preferredLanguage; }
    public Map<String, Object> getReadingPreferences() { return readingPreferences; }
    public void setReadingPreferences(Map<String, Object> readingPreferences) { this.readingPreferences = readingPreferences; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
