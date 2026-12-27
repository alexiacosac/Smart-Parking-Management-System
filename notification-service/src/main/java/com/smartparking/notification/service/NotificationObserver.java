package com.smartparking.notification.service;

import com.smartparking.notification.channel.NotificationChannel;
import com.smartparking.notification.channel.NotificationChannelFactory;
import com.smartparking.notification.event.ParkingEvent;
import com.smartparking.notification.event.ParkingEventListener;
import com.smartparking.notification.event.Recipient;
import com.smartparking.notification.event.ReservationCreatedEvent;
import com.smartparking.notification.event.ReservationExpiredEvent;
import com.smartparking.notification.event.SessionCompletedEvent;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Observer pattern, with RabbitMQ between the publisher and this observer. */
@Component
public class NotificationObserver implements ParkingEventListener {
    private final NotificationChannelFactory factory;
    private final NotificationLog log;
    private final DateTimeFormatter time;

    public NotificationObserver(NotificationChannelFactory factory, NotificationLog log,
                                @Value("${parking.time-zone}") ZoneId zone) {
        this.factory = factory;
        this.log = log;
        this.time = DateTimeFormatter.ofPattern("HH:mm").withZone(zone);
    }

    @Override
    public void onEvent(ParkingEvent event) {
        if (event instanceof ReservationCreatedEvent e) {
            notify(e, e.recipient(), "Space " + e.spaceCode() + " is reserved for you until "
                    + time.format(e.expiresAt()));
        } else if (event instanceof ReservationExpiredEvent e) {
            notify(e, e.recipient(), "Your reservation " + e.reservationId() + " for space " + e.spaceCode()
                    + " has expired");
        } else if (event instanceof SessionCompletedEvent e) {
            notify(e, e.recipient(), "Session ended: " + e.durationMinutes() + " min, paid "
                    + e.cost().setScale(2) + " RON");
        }
        // SpaceStatusChangedEvent is ignored: it is not for users
    }

    private void notify(ParkingEvent event, Recipient user, String message) {
        if (log.contains(event.eventId())) {
            return; // RabbitMQ may deliver a message twice
        }
        NotificationChannel channel = factory.create(user.preferredChannel());
        String address = channel.send(user, message);
        log.add(new Notification(event.eventId(), event.getClass().getSimpleName().replace("Event", ""),
                user.userId(), channel.type(), address, message, Instant.now()));
    }
}
