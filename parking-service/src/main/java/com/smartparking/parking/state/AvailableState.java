package com.smartparking.parking.state;

import com.smartparking.parking.domain.ParkingSpace;
import com.smartparking.parking.domain.SpaceStatus;

public class AvailableState implements ParkingSpaceState {

    @Override
    public SpaceStatus status() {
        return SpaceStatus.AVAILABLE;
    }

    @Override
    public void reserve(ParkingSpace space) {
        space.changeState(new ReservedState());
    }

    @Override
    public void occupy(ParkingSpace space) {
        space.changeState(new OccupiedState());
    }

    @Override
    public void markOutOfService(ParkingSpace space) {
        space.changeState(new OutOfServiceState());
    }
}
