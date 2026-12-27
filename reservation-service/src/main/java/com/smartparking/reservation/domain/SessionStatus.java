package com.smartparking.reservation.domain;

public enum SessionStatus {
    /** The car is parked. */
    ACTIVE,
    /** The exit was recorded but the payment has not succeeded yet; the space stays occupied. */
    UNPAID,
    COMPLETED
}
