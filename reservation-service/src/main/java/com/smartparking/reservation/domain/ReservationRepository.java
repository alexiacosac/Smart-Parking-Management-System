package com.smartparking.reservation.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReservationRepository extends JpaRepository<Reservation, String> {
    List<Reservation> findAllByOrderByCreatedAtDesc();

    List<Reservation> findByUserIdOrderByCreatedAtDesc(String userId);

    Optional<Reservation> findFirstByUserIdAndSpaceIdAndStatus(String userId, String spaceId, ReservationStatus status);

    List<Reservation> findByStatusAndExpiresAtLessThanEqual(ReservationStatus status, Instant now);
}
