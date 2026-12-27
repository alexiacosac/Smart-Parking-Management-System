package com.smartparking.notification.event;

public record ReservationExpiredEvent(String eventId, Recipient recipient, String reservationId, String spaceCode)
        implements ParkingEvent {
}
