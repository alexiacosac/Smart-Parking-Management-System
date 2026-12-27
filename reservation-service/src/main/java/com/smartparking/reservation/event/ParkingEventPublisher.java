package com.smartparking.reservation.event;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Subject of the Observer pattern. It does not know what its listeners do. */
@Component
public class ParkingEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(ParkingEventPublisher.class);
    private final List<ParkingEventListener> listeners;

    public ParkingEventPublisher(List<ParkingEventListener> listeners) {
        this.listeners = new CopyOnWriteArrayList<>(listeners);
    }

    public void subscribe(ParkingEventListener listener) {
        listeners.add(listener);
    }

    public void unsubscribe(ParkingEventListener listener) {
        listeners.remove(listener);
    }

    /** Call it after the change is committed. A failing listener does not affect the others. */
    public void publish(ParkingEvent event) {
        for (ParkingEventListener listener : listeners) {
            try {
                listener.onEvent(event);
            } catch (RuntimeException e) {
                log.error("{} failed for {}", listener.getClass().getSimpleName(), event, e);
            }
        }
    }
}
