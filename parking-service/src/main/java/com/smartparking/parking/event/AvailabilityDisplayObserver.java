package com.smartparking.parking.event;

import com.smartparking.parking.domain.ParkingLocationRepository;
import com.smartparking.parking.service.NotFoundException;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Observer that keeps the availability display up to date. The counters are recalculated from the
 * database on each event (so they are also right after a restart) and pushed to every open display
 * with Server-Sent Events.
 */
@Component
public class AvailabilityDisplayObserver implements ParkingEventListener {
    private final ParkingLocationRepository locations;
    private final Map<String, List<SseEmitter>> displays = new ConcurrentHashMap<>();

    public AvailabilityDisplayObserver(ParkingLocationRepository locations) {
        this.locations = locations;
    }

    @Override
    public synchronized void onEvent(ParkingEvent event) {
        if (event instanceof SpaceStatusChangedEvent changed) {
            List<SseEmitter> open = displays.getOrDefault(changed.locationId(), List.of());
            if (!open.isEmpty()) {
                AvailabilityView view = snapshot(changed.locationId());
                open.forEach(display -> send(display, view));
            }
        }
    }

    public AvailabilityView snapshot(String locationId) {
        return locations.findWithSpaces(locationId).map(AvailabilityView::of)
                .orElseThrow(() -> new NotFoundException("Location " + locationId + " not found"));
    }

    /** Opens a live display: the current snapshot first, then one message per change. */
    public synchronized SseEmitter openDisplay(String locationId) {
        AvailabilityView view = snapshot(locationId);
        SseEmitter display = new SseEmitter(Duration.ofMinutes(30).toMillis());
        List<SseEmitter> open = displays.computeIfAbsent(locationId, id -> new CopyOnWriteArrayList<>());
        open.add(display);
        display.onCompletion(() -> open.remove(display));
        display.onTimeout(display::complete);
        display.onError(e -> open.remove(display));
        send(display, view);
        return display;
    }

    private void send(SseEmitter display, AvailabilityView view) {
        try {
            display.send(SseEmitter.event().name("availability").data(view, MediaType.APPLICATION_JSON));
        } catch (IOException | IllegalStateException e) {
            display.completeWithError(e); // the client is gone; the callbacks remove the display
        }
    }
}
