package com.smartparking.reservation.client;

import java.math.BigDecimal;

/** Answer of payment-service. */
public record Payment(String id, String sessionId, BigDecimal amount, PaymentMethod method, Status status,
                      String transactionId, String message) {
    public enum Status {
        SUCCESS, DECLINED
    }
}
