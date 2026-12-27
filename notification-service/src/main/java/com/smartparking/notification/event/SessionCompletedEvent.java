package com.smartparking.notification.event;

import java.math.BigDecimal;

public record SessionCompletedEvent(String eventId, Recipient recipient, String sessionId, String spaceCode,
                                    long durationMinutes, BigDecimal cost, String paymentMethod)
        implements ParkingEvent {
}
