package com.smartparking.parking.state;

import com.smartparking.parking.domain.ParkingSpace;
import com.smartparking.parking.domain.SpaceStatus;

public class OccupiedState implements ParkingSpaceState {

    @Override
    public SpaceStatus status() {
        return SpaceStatus.OCCUPIED;
    }

    @Override
    public void release(ParkingSpace space) {
        space.changeState(new AvailableState());
    }
}
