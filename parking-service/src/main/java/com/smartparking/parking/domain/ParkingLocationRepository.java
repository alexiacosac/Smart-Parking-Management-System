package com.smartparking.parking.domain;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ParkingLocationRepository extends JpaRepository<ParkingLocation, String> {

    @Query("select distinct l from ParkingLocation l left join fetch l.spaces where l.id = :id")
    Optional<ParkingLocation> findWithSpaces(String id);

    @Query("select distinct l from ParkingLocation l left join fetch l.spaces order by l.name")
    List<ParkingLocation> findAllWithSpaces();
}
