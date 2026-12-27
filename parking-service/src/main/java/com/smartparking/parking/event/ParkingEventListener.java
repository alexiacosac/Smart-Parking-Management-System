package com.smartparking.parking.event;

/** Observer. */
public interface ParkingEventListener {
    void onEvent(ParkingEvent event);
}
