package com.kqm.publishing.infrastructure.persistence.mongo.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.UUID;

@Document(collection = "payments")
public class PaymentDoc {
    @Id
    private String id = UUID.randomUUID().toString();
    @Indexed
    private String orderId;
    @Indexed
    private String userId;
    private String gateway = "RAZORPAY";
    @Indexed(sparse = true, unique = true)
    private String razorpayOrderId;
    @Indexed(sparse = true, unique = true)
    private String razorpayPaymentId;
    private boolean razorpaySignatureVerified;
    private long amountMinor;
    private String currency = "INR";
    private String status = "INITIATED"; // INITIATED, CAPTURED, FAILED, REFUNDED
    private String failureReason;
    @Indexed(unique = true)
    private String idempotencyKey;
    private long refundedAmountMinor;
    private Instant reconciledAt;
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getGateway() { return gateway; }
    public void setGateway(String gateway) { this.gateway = gateway; }
    public String getRazorpayOrderId() { return razorpayOrderId; }
    public void setRazorpayOrderId(String razorpayOrderId) { this.razorpayOrderId = razorpayOrderId; }
    public String getRazorpayPaymentId() { return razorpayPaymentId; }
    public void setRazorpayPaymentId(String razorpayPaymentId) { this.razorpayPaymentId = razorpayPaymentId; }
    public boolean isRazorpaySignatureVerified() { return razorpaySignatureVerified; }
    public void setRazorpaySignatureVerified(boolean razorpaySignatureVerified) { this.razorpaySignatureVerified = razorpaySignatureVerified; }
    public long getAmountMinor() { return amountMinor; }
    public void setAmountMinor(long amountMinor) { this.amountMinor = amountMinor; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    public long getRefundedAmountMinor() { return refundedAmountMinor; }
    public void setRefundedAmountMinor(long refundedAmountMinor) { this.refundedAmountMinor = refundedAmountMinor; }
    public Instant getReconciledAt() { return reconciledAt; }
    public void setReconciledAt(Instant reconciledAt) { this.reconciledAt = reconciledAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
