package com.smartparking.parking.event;

import com.smartparking.parking.domain.ParkingSpace;
import com.smartparking.parking.domain.SpaceStatus;
import java.time.Instant;
import java.util.UUID;

public record SpaceStatusChangedEvent(String eventId, Instant occurredAt, String locationId, String spaceId,
                                      String spaceCode, SpaceStatus oldStatus, SpaceStatus newStatus)
        implements ParkingEvent {

    public static SpaceStatusChangedEvent of(ParkingSpace space, SpaceStatus oldStatus) {
        return new SpaceStatusChangedEvent(UUID.randomUUID().toString(), Instant.now(),
                space.getLocation().getId(), space.getId(), space.getCode(), oldStatus, space.getStatus());
    }

    @Override
    public String routingKey() {
        return "space.status-changed";
    }
}
