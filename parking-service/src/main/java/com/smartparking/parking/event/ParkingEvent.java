package com.smartparking.parking.event;

import java.time.Instant;

public interface ParkingEvent {
    String eventId();

    Instant occurredAt();

    /** Routing key used on the RabbitMQ exchange. */
    String routingKey();
}
