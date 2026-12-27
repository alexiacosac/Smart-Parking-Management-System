package com.smartparking.parking.domain;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ParkingSpaceRepository extends JpaRepository<ParkingSpace, String> {

    @Query("select s from ParkingSpace s join fetch s.location where s.id = :id")
    Optional<ParkingSpace> findWithLocation(String id);

    boolean existsByLocationIdAndCode(String locationId, String code);
}
