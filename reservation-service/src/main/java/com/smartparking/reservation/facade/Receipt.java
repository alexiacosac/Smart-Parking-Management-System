package com.smartparking.reservation.facade;

import com.smartparking.reservation.client.Payment;
import com.smartparking.reservation.client.PaymentMethod;
import com.smartparking.reservation.domain.ParkingSession;
import java.math.BigDecimal;
import java.time.Instant;

public record Receipt(String sessionId, String spaceCode, Instant entryTime, Instant exitTime, long durationMinutes,
                      BigDecimal cost, PaymentMethod method, Payment.Status paymentStatus, String transactionId) {

    static Receipt of(ParkingSession session, Payment payment) {
        return new Receipt(session.getId(), session.getSpaceCode(), session.getEntryTime(), session.getExitTime(),
                session.getDurationMinutes(), session.getCost(), payment.method(), payment.status(),
                payment.transactionId());
    }
}
