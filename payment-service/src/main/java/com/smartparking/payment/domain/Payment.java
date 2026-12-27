package com.smartparking.payment.domain;

import com.smartparking.payment.processor.PaymentResult;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/** One payment attempt. Declined attempts are kept too, so the history is complete. */
@Entity
@Table(name = "payment")
public class Payment {
    @Id
    private String id;
    private String sessionId;
    private BigDecimal amount;
    @Enumerated(EnumType.STRING)
    private PaymentMethod method;
    @Enumerated(EnumType.STRING)
    private PaymentStatus status;
    private String transactionId;
    private String message;
    private Instant createdAt;

    protected Payment() {
    }

    public Payment(String id, String sessionId, BigDecimal amount, PaymentMethod method, PaymentResult result) {
        this.id = id;
        this.sessionId = sessionId;
        this.amount = amount;
        this.method = method;
        this.status = result.approved() ? PaymentStatus.SUCCESS : PaymentStatus.DECLINED;
        this.transactionId = result.transactionId();
        this.message = result.message();
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getSessionId() {
        return sessionId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public String getMessage() {
        return message;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
