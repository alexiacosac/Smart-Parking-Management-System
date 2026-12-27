package com.smartparking.parking.state;

import com.smartparking.parking.domain.ParkingSpace;
import com.smartparking.parking.domain.SpaceStatus;

public class OutOfServiceState implements ParkingSpaceState {

    @Override
    public SpaceStatus status() {
        return SpaceStatus.OUT_OF_SERVICE;
    }

    @Override
    public void release(ParkingSpace space) {
        space.changeState(new AvailableState());
    }
}
