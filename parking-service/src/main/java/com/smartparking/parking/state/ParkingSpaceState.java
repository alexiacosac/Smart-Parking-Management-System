package com.smartparking.parking.state;

import com.smartparking.parking.domain.ParkingSpace;
import com.smartparking.parking.domain.SpaceStatus;

/** State pattern: by default every operation is illegal; each state overrides only what it allows. */
public interface ParkingSpaceState {

    SpaceStatus status();

    default void reserve(ParkingSpace space) {
        throw new InvalidStateTransitionException(space, "reserve");
    }

    default void occupy(ParkingSpace space) {
        throw new InvalidStateTransitionException(space, "occupy");
    }

    default void release(ParkingSpace space) {
        throw new InvalidStateTransitionException(space, "release");
    }

    default void markOutOfService(ParkingSpace space) {
        throw new InvalidStateTransitionException(space, "mark out of service");
    }

    static ParkingSpaceState of(SpaceStatus status) {
        return switch (status) {
            case AVAILABLE -> new AvailableState();
            case RESERVED -> new ReservedState();
            case OCCUPIED -> new OccupiedState();
            case OUT_OF_SERVICE -> new OutOfServiceState();
        };
    }
}
