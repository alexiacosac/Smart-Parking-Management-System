package com.smartparking.parking.event;

import com.smartparking.parking.domain.ParkingLocation;
import com.smartparking.parking.domain.SpaceStatus;
import com.smartparking.parking.domain.SpaceType;
import java.time.Instant;
import java.util.List;

public record AvailabilityView(String locationId, String locationName, int total, long available, long reserved,
                               long occupied, long outOfService, List<SpaceView> spaces, Instant updatedAt) {

    public record SpaceView(String id, String code, SpaceType type, SpaceStatus status) {
    }

    static AvailabilityView of(ParkingLocation location) {
        return new AvailabilityView(location.getId(), location.getName(), location.getSpaces().size(),
                location.countByStatus(SpaceStatus.AVAILABLE), location.countByStatus(SpaceStatus.RESERVED),
                location.countByStatus(SpaceStatus.OCCUPIED), location.countByStatus(SpaceStatus.OUT_OF_SERVICE),
                location.getSpaces().stream()
                        .map(s -> new SpaceView(s.getId(), s.getCode(), s.getType(), s.getStatus())).toList(),
                Instant.now());
    }
}
