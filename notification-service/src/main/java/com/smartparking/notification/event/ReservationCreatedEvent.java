package com.smartparking.notification.event;

import java.time.Instant;

public record ReservationCreatedEvent(String eventId, Recipient recipient, String reservationId, String spaceCode,
                                      Instant expiresAt) implements ParkingEvent {
}
