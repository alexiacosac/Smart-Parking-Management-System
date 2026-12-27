package com.smartparking.reservation.event;

import com.smartparking.reservation.domain.Reservation;
import com.smartparking.reservation.domain.User;
import java.time.Instant;
import java.util.UUID;

public record ReservationExpiredEvent(String eventId, Instant occurredAt, Recipient recipient, String reservationId,
                                      String spaceId, String spaceCode, Instant expiresAt) implements ParkingEvent {

    public static ReservationExpiredEvent of(Reservation reservation, User user) {
        return new ReservationExpiredEvent(UUID.randomUUID().toString(), Instant.now(), Recipient.of(user),
                reservation.getId(), reservation.getSpaceId(), reservation.getSpaceCode(), reservation.getExpiresAt());
    }

    @Override
    public String routingKey() {
        return "reservation.expired";
    }
}
