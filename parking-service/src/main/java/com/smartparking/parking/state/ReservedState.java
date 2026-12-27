package com.smartparking.parking.state;

import com.smartparking.parking.domain.ParkingSpace;
import com.smartparking.parking.domain.SpaceStatus;

public class ReservedState implements ParkingSpaceState {

    @Override
    public SpaceStatus status() {
        return SpaceStatus.RESERVED;
    }

    @Override
    public void occupy(ParkingSpace space) {
        space.changeState(new OccupiedState());
    }

    @Override
    public void release(ParkingSpace space) {
        space.changeState(new AvailableState());
    }
}
