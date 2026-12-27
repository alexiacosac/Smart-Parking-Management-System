package com.smartparking.reservation.facade;

import com.smartparking.reservation.client.Payment;
import com.smartparking.reservation.client.PaymentClient;
import com.smartparking.reservation.client.PaymentMethod;
import com.smartparking.reservation.domain.ParkingSession;
import com.smartparking.reservation.domain.Reservation;
import com.smartparking.reservation.event.ParkingEventPublisher;
import com.smartparking.reservation.event.SessionCompletedEvent;
import com.smartparking.reservation.service.ReservationService;
import com.smartparking.reservation.service.SessionService;
import com.smartparking.reservation.service.UserService;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Component;

/** Facade pattern: the only class that knows the order of the reserve / park / pay workflow. */
@Component
public class ParkingFacade {
    private final ReservationService reservationService;
    private final SessionService sessionService;
    private final UserService userService;
    private final PaymentClient paymentClient;
    private final ParkingEventPublisher publisher;

    public ParkingFacade(ReservationService reservationService, SessionService sessionService,
                         UserService userService, PaymentClient paymentClient, ParkingEventPublisher publisher) {
        this.reservationService = reservationService;
        this.sessionService = sessionService;
        this.userService = userService;
        this.paymentClient = paymentClient;
        this.publisher = publisher;
    }

    public Reservation reserveSpace(String userId, String spaceId) {
        return reservationService.reserve(userId, spaceId, Instant.now());
    }

    public Reservation cancelReservation(String id) {
        return reservationService.cancel(id);
    }

    public List<Reservation> expireReservations() {
        return reservationService.expireOverdue(Instant.now());
    }

    public ParkingSession startSession(String userId, String spaceId, Instant entry) {
        return sessionService.start(userId, spaceId, entry);
    }

    /**
     * A small saga instead of one global transaction. If a step fails, the session stays UNPAID, the space
     * stays OCCUPIED, and calling this method again continues safely: the payment is made at most once.
     */
    public Receipt endSessionAndPay(String sessionId, PaymentMethod method, Instant exit) {
        ParkingSession session = sessionService.end(sessionId, exit);
        Payment payment = paymentClient.pay(session, method);
        if (payment.status() != Payment.Status.SUCCESS) {
            throw new PaymentFailedException(sessionId, payment.message());
        }
        ParkingSession completed = sessionService.releaseSpace(session);
        publisher.publish(SessionCompletedEvent.of(completed, payment, userService.getUser(completed.getUserId())));
        return Receipt.of(completed, payment);
    }
}
