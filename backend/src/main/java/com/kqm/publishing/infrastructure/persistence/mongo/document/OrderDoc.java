package com.kqm.publishing.infrastructure.persistence.mongo.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Document(collection = "orders")
public class OrderDoc {
    @Id
    private String id = UUID.randomUUID().toString();
    @Indexed(unique = true)
    private String orderNumber;
    @Indexed
    private String userId;
    private List<OrderLineItem> items = List.of();
    private String couponCode;
    private long subtotalMinor;
    private long discountTotalMinor;
    private long taxTotalMinor;
    private long grandTotalMinor;
    private String currency = "INR";
    private String status = "CREATED"; // CREATED, PAYMENT_PENDING, PAID, FAILED, CANCELLED, REFUNDED
    private String invoiceNumber;
    private String invoiceObjectKey;
    private Map<String, String> billingAddress = Map.of();
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();

    public record OrderLineItem(
        String bookId,
        String titleSnapshot,
        long unitPriceMinor,
        long discountMinor,
        long taxMinor,
        long lineTotalMinor
    ) {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public List<OrderLineItem> getItems() { return items; }
    public void setItems(List<OrderLineItem> items) { this.items = items; }
    public String getCouponCode() { return couponCode; }
    public void setCouponCode(String couponCode) { this.couponCode = couponCode; }
    public long getSubtotalMinor() { return subtotalMinor; }
    public void setSubtotalMinor(long subtotalMinor) { this.subtotalMinor = subtotalMinor; }
    public long getDiscountTotalMinor() { return discountTotalMinor; }
    public void setDiscountTotalMinor(long discountTotalMinor) { this.discountTotalMinor = discountTotalMinor; }
    public long getTaxTotalMinor() { return taxTotalMinor; }
    public void setTaxTotalMinor(long taxTotalMinor) { this.taxTotalMinor = taxTotalMinor; }
    public long getGrandTotalMinor() { return grandTotalMinor; }
    public void setGrandTotalMinor(long grandTotalMinor) { this.grandTotalMinor = grandTotalMinor; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }
    public String getInvoiceObjectKey() { return invoiceObjectKey; }
    public void setInvoiceObjectKey(String invoiceObjectKey) { this.invoiceObjectKey = invoiceObjectKey; }
    public Map<String, String> getBillingAddress() { return billingAddress; }
    public void setBillingAddress(Map<String, String> billingAddress) { this.billingAddress = billingAddress; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
