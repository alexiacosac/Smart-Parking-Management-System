package com.smartparking.payment.processor;

import java.util.UUID;

public record PaymentResult(boolean approved, String transactionId, String message) {

    static PaymentResult approved(String prefix) {
        return new PaymentResult(true, prefix + "-" + UUID.randomUUID().toString().substring(0, 8), "approved");
    }

    static PaymentResult declined(String reason) {
        return new PaymentResult(false, null, reason);
    }
}
