package com.smartparking.notification.event;

/** Observer. */
public interface ParkingEventListener {
    void onEvent(ParkingEvent event);
}
