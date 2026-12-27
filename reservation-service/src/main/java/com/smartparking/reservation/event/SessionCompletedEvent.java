package com.smartparking.reservation.event;

import com.smartparking.reservation.client.Payment;
import com.smartparking.reservation.domain.ParkingSession;
import com.smartparking.reservation.domain.User;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record SessionCompletedEvent(String eventId, Instant occurredAt, Recipient recipient, String sessionId,
                                    String spaceCode, long durationMinutes, BigDecimal cost, String paymentMethod,
                                    String transactionId) implements ParkingEvent {

    public static SessionCompletedEvent of(ParkingSession session, Payment payment, User user) {
        return new SessionCompletedEvent(UUID.randomUUID().toString(), Instant.now(), Recipient.of(user),
                session.getId(), session.getSpaceCode(), session.getDurationMinutes(), session.getCost(),
                payment.method().name(), payment.transactionId());
    }

    @Override
    public String routingKey() {
        return "session.completed";
    }
}
