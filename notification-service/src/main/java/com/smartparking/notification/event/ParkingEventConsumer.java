package com.smartparking.notification.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Receives the messages from RabbitMQ and hands them to the observers. */
@Component
public class ParkingEventConsumer {
    private static final Map<String, Class<? extends ParkingEvent>> TYPES = Map.of(
            "reservation.created", ReservationCreatedEvent.class,
            "reservation.expired", ReservationExpiredEvent.class,
            "session.completed", SessionCompletedEvent.class,
            "space.status-changed", SpaceStatusChangedEvent.class);

    private final ObjectMapper objectMapper;
    private final List<ParkingEventListener> listeners;

    public ParkingEventConsumer(ObjectMapper objectMapper, List<ParkingEventListener> listeners) {
        this.objectMapper = objectMapper;
        this.listeners = listeners;
    }

    @RabbitListener(queues = RabbitMqConfig.QUEUE)
    public void receive(Message message) throws IOException {
        Class<? extends ParkingEvent> type = TYPES.get(message.getMessageProperties().getReceivedRoutingKey());
        if (type != null) { // an event type added later by another service is not our concern
            ParkingEvent event = objectMapper.readValue(message.getBody(), type);
            listeners.forEach(listener -> listener.onEvent(event));
        }
    }
}
