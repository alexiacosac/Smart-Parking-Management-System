package com.smartparking.reservation.facade;

public class PaymentFailedException extends RuntimeException {
    public PaymentFailedException(String sessionId, String reason) {
        super("Payment for session " + sessionId + " was declined: " + reason
                + ". The space stays OCCUPIED, try again with another method.");
    }
}
