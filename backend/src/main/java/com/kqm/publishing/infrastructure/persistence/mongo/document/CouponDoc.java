package com.kqm.publishing.infrastructure.persistence.mongo.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Document(collection = "coupons")
public class CouponDoc {
    @Id
    private String id = UUID.randomUUID().toString();
    @Indexed(unique = true)
    private String code;
    private String discountType; // PERCENTAGE, FIXED_MINOR
    private long discountValue;
    private Long maxDiscountMinor;
    private Long minOrderMinor;
    private Instant validFrom;
    private Instant validUntil;
    private Integer usageLimitTotal;
    private int usedCount;
    private List<String> applicableCategoryIds = List.of();
    private String status = "ACTIVE";

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getDiscountType() { return discountType; }
    public void setDiscountType(String discountType) { this.discountType = discountType; }
    public long getDiscountValue() { return discountValue; }
    public void setDiscountValue(long discountValue) { this.discountValue = discountValue; }
    public Long getMaxDiscountMinor() { return maxDiscountMinor; }
    public void setMaxDiscountMinor(Long maxDiscountMinor) { this.maxDiscountMinor = maxDiscountMinor; }
    public Long getMinOrderMinor() { return minOrderMinor; }
    public void setMinOrderMinor(Long minOrderMinor) { this.minOrderMinor = minOrderMinor; }
    public Instant getValidFrom() { return validFrom; }
    public void setValidFrom(Instant validFrom) { this.validFrom = validFrom; }
    public Instant getValidUntil() { return validUntil; }
    public void setValidUntil(Instant validUntil) { this.validUntil = validUntil; }
    public Integer getUsageLimitTotal() { return usageLimitTotal; }
    public void setUsageLimitTotal(Integer usageLimitTotal) { this.usageLimitTotal = usageLimitTotal; }
    public int getUsedCount() { return usedCount; }
    public void setUsedCount(int usedCount) { this.usedCount = usedCount; }
    public List<String> getApplicableCategoryIds() { return applicableCategoryIds; }
    public void setApplicableCategoryIds(List<String> applicableCategoryIds) { this.applicableCategoryIds = applicableCategoryIds; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
