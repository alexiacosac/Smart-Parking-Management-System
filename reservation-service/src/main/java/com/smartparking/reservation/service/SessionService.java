package com.smartparking.reservation.service;

import com.smartparking.reservation.client.ParkingClient;
import com.smartparking.reservation.client.SpaceInfo;
import com.smartparking.reservation.domain.ParkingSession;
import com.smartparking.reservation.domain.ParkingSessionRepository;
import com.smartparking.reservation.domain.Reservation;
import com.smartparking.reservation.domain.SessionStatus;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class SessionService {
    private final ParkingSessionRepository sessions;
    private final ReservationService reservations;
    private final UserService users;
    private final ParkingClient parking;
    private final TransactionTemplate transaction;
    private final IdGenerator ids;

    public SessionService(ParkingSessionRepository sessions, ReservationService reservations, UserService users,
                          ParkingClient parking, TransactionTemplate transaction, IdGenerator ids) {
        this.sessions = sessions;
        this.reservations = reservations;
        this.users = users;
        this.parking = parking;
        this.transaction = transaction;
        this.ids = ids;
    }

    public List<ParkingSession> find(String userId) {
        return userId == null ? sessions.findAllByOrderByEntryTimeDesc()
                : sessions.findByUserIdOrderByEntryTimeDesc(userId);
    }

    public ParkingSession getSession(String id) {
        return sessions.findById(id).orElseThrow(() -> new NotFoundException("Session " + id + " not found"));
    }

    /** Works with the driver's own reservation, or without one if the space is available. */
    public ParkingSession start(String userId, String spaceId, Instant entry) {
        requireNotInFuture(entry, "entryTime");
        users.getUser(userId);
        String id = ids.nextSessionId();
        String reservationId = reservations.findActive(userId, spaceId, Instant.now())
                .map(Reservation::getId).orElse(null);
        try {
            SpaceInfo space = parking.occupy(spaceId, id, reservationId);
            return transaction.execute(tx -> {
                if (reservationId != null) {
                    reservations.getReservation(reservationId).complete();
                }
                return sessions.save(new ParkingSession(id, userId, spaceId, space.code(), space.locationId(),
                        reservationId, entry));
            });
        } catch (RuntimeException e) {
            parking.tryRelease(spaceId, id); // does nothing if the space was not occupied by this session
            throw e;
        }
    }

    /** Records exit time and cost. After a declined payment the values of the first attempt are kept. */
    public ParkingSession end(String sessionId, Instant exit) {
        ParkingSession session = getSession(sessionId);
        if (session.getStatus() == SessionStatus.UNPAID) {
            return session;
        }
        if (session.getStatus() == SessionStatus.COMPLETED) {
            throw new ConflictException("Session " + sessionId + " is already completed");
        }
        requireNotInFuture(exit, "exitTime");
        BigDecimal cost = parking.calculateCost(session.getLocationId(), session.getEntryTime(), exit);
        return transaction.execute(tx -> {
            ParkingSession current = getSession(sessionId);
            current.end(exit, cost);
            return current;
        });
    }

    public ParkingSession releaseSpace(ParkingSession session) {
        parking.release(session.getSpaceId(), session.getId());
        return transaction.execute(tx -> {
            ParkingSession current = getSession(session.getId());
            current.complete();
            return current;
        });
    }

    private void requireNotInFuture(Instant time, String field) {
        if (time.isAfter(Instant.now().plus(Duration.ofMinutes(1)))) { // small clock differences are fine
            throw new IllegalArgumentException(field + " cannot be in the future");
        }
    }
}
