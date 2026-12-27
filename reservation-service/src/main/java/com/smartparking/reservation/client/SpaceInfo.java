package com.smartparking.reservation.client;

/** Answer of parking-service. */
public record SpaceInfo(String id, String code, String status, String locationId) {
}
