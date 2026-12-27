package com.smartparking.parking.state;

import com.smartparking.parking.domain.ParkingSpace;

public class InvalidStateTransitionException extends RuntimeException {
    public InvalidStateTransitionException(ParkingSpace space, String operation) {
        super("Space " + space.getCode() + " is " + space.getStatus() + " - cannot " + operation);
    }
}
