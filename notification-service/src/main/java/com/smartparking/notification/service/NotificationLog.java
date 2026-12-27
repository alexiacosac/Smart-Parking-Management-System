package com.smartparking.notification.service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import org.springframework.stereotype.Component;

/** The most recent notifications, only in memory: this service has no database by design. */
@Component
public class NotificationLog {
    private static final int LIMIT = 500;
    private final Deque<Notification> recent = new ArrayDeque<>();

    public synchronized void add(Notification notification) {
        recent.addFirst(notification);
        if (recent.size() > LIMIT) {
            recent.removeLast();
        }
    }

    public synchronized boolean contains(String eventId) {
        return recent.stream().anyMatch(n -> n.eventId().equals(eventId));
    }

    public synchronized List<Notification> find(String userId) {
        return recent.stream().filter(n -> userId == null || n.userId().equals(userId)).toList();
    }
}
