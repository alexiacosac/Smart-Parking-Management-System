package com.smartparking.notification.event;

public record SpaceStatusChangedEvent(String eventId, String spaceId, String spaceCode, String oldStatus,
                                      String newStatus) implements ParkingEvent {
}
