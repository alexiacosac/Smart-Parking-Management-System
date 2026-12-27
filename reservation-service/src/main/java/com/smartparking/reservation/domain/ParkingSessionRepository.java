package com.smartparking.reservation.domain;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParkingSessionRepository extends JpaRepository<ParkingSession, String> {
    List<ParkingSession> findAllByOrderByEntryTimeDesc();

    List<ParkingSession> findByUserIdOrderByEntryTimeDesc(String userId);
}
