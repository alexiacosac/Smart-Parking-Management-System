package com.smartparking.reservation.event;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Observer that forwards every event to RabbitMQ, where the other services can consume it. */
@Component
public class RabbitMqEventForwarder implements ParkingEventListener {
    private final RabbitTemplate rabbitTemplate;
    private final String exchange;

    public RabbitMqEventForwarder(RabbitTemplate rabbitTemplate, @Value("${parking.events.exchange}") String exchange) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
    }

    @Override
    public void onEvent(ParkingEvent event) {
        rabbitTemplate.convertAndSend(exchange, event.routingKey(), event);
    }
}
