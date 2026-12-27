package com.smartparking.reservation.service;

import com.smartparking.reservation.client.ParkingClient;
import com.smartparking.reservation.client.ServiceUnavailableException;
import com.smartparking.reservation.client.SpaceInfo;
import com.smartparking.reservation.domain.Reservation;
import com.smartparking.reservation.domain.ReservationRepository;
import com.smartparking.reservation.domain.ReservationStatus;
import com.smartparking.reservation.domain.User;
import com.smartparking.reservation.event.ParkingEventPublisher;
import com.smartparking.reservation.event.ReservationCreatedEvent;
import com.smartparking.reservation.event.ReservationExpiredEvent;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class ReservationService {
    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);
    private final ReservationRepository reservations;
    private final UserService users;
    private final ParkingClient parking;
    private final ParkingEventPublisher publisher;
    private final TransactionTemplate transaction;
    private final IdGenerator ids;
    private final Duration hold;

    public ReservationService(ReservationRepository reservations, UserService users, ParkingClient parking,
                              ParkingEventPublisher publisher, TransactionTemplate transaction, IdGenerator ids,
                              @Value("${reservation.hold}") Duration hold) {
        this.reservations = reservations;
        this.users = users;
        this.parking = parking;
        this.publisher = publisher;
        this.transaction = transaction;
        this.ids = ids;
        this.hold = hold;
    }

    public List<Reservation> find(String userId) {
        return userId == null ? reservations.findAllByOrderByCreatedAtDesc()
                : reservations.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public Reservation getReservation(String id) {
        return reservations.findById(id)
                .orElseThrow(() -> new NotFoundException("Reservation " + id + " not found"));
    }

    public Reservation reserve(String userId, String spaceId, Instant now) {
        User user = users.getUser(userId);
        String id = ids.nextReservationId();
        Reservation reservation;
        try {
            SpaceInfo space = parking.reserve(spaceId, id); // 409 here = the space is not available
            reservation = reservations.save(new Reservation(id, userId, spaceId, space.code(),
                    space.locationId(), now, now.plus(hold)));
        } catch (ConflictException | NotFoundException e) {
            throw e; // the space was not reserved for us, so there is nothing to undo
        } catch (RuntimeException e) {
            parking.tryRelease(spaceId, id);
            throw e;
        }
        publisher.publish(ReservationCreatedEvent.of(reservation, user));
        return reservation;
    }

    public Reservation cancel(String id) {
        return finish(getReservation(id), "cancel", Reservation::cancel);
    }

    public List<Reservation> expireOverdue(Instant now) {
        List<Reservation> expired = new ArrayList<>();
        for (Reservation overdue : reservations.findByStatusAndExpiresAtLessThanEqual(ReservationStatus.ACTIVE, now)) {
            try {
                expired.add(expire(overdue));
            } catch (ServiceUnavailableException e) {
                log.warn("Reservation {} will be expired at the next check: {}", overdue.getId(), e.getMessage());
            } catch (RuntimeException e) {
                log.warn("Reservation {} was not expired: {}", overdue.getId(), e.getMessage());
            }
        }
        return expired;
    }

    /** The driver's valid reservation for this space, if there is one. */
    Optional<Reservation> findActive(String userId, String spaceId, Instant now) {
        Optional<Reservation> active =
                reservations.findFirstByUserIdAndSpaceIdAndStatus(userId, spaceId, ReservationStatus.ACTIVE);
        if (active.isPresent() && active.get().isOverdue(now)) {
            expire(active.get());
            return Optional.empty();
        }
        return active;
    }

    private Reservation expire(Reservation reservation) {
        Reservation expired = finish(reservation, "expire", Reservation::expire);
        publisher.publish(ReservationExpiredEvent.of(expired, users.getUser(expired.getUserId())));
        return expired;
    }

    /** Frees the space first: if that fails, the reservation stays ACTIVE and the step can be repeated. */
    private Reservation finish(Reservation reservation, String operation, Consumer<Reservation> change) {
        reservation.requireActive(operation);
        parking.release(reservation.getSpaceId(), reservation.getId());
        return transaction.execute(tx -> {
            Reservation current = getReservation(reservation.getId());
            change.accept(current);
            return current;
        });
    }
}
