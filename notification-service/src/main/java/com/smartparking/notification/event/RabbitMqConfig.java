package com.smartparking.notification.event;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Durable queue: messages wait here while this service is down. Broken messages go to the dead-letter queue. */
@Configuration
public class RabbitMqConfig {
    public static final String QUEUE = "notification.events";
    public static final String DEAD_LETTER_QUEUE = "notification.events.dlq";

    @Bean
    TopicExchange parkingEventsExchange(@Value("${parking.events.exchange}") String name) {
        return new TopicExchange(name);
    }

    @Bean
    Queue notificationQueue() {
        return QueueBuilder.durable(QUEUE).deadLetterExchange("").deadLetterRoutingKey(DEAD_LETTER_QUEUE).build();
    }

    @Bean
    Queue deadLetterQueue() {
        return QueueBuilder.durable(DEAD_LETTER_QUEUE).build();
    }

    @Bean
    Binding allParkingEvents(Queue notificationQueue, TopicExchange parkingEventsExchange) {
        return BindingBuilder.bind(notificationQueue).to(parkingEventsExchange).with("#");
    }
}
