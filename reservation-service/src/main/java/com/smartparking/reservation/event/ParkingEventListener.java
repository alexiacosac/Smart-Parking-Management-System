package com.smartparking.reservation.event;

/** Observer. */
public interface ParkingEventListener {
    void onEvent(ParkingEvent event);
}
