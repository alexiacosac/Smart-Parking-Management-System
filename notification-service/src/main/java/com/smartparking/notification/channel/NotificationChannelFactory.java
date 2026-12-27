package com.smartparking.notification.channel;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Factory Method pattern: returns the channel that matches the user's preference. */
@Component
public class NotificationChannelFactory {
    private final Map<ChannelType, NotificationChannel> channels = new EnumMap<>(ChannelType.class);

    public NotificationChannelFactory(List<NotificationChannel> available) {
        available.forEach(c -> channels.put(c.type(), c));
    }

    public NotificationChannel create(ChannelType type) {
        NotificationChannel channel = type == null ? null : channels.get(type);
        if (channel == null) {
            throw new IllegalArgumentException("Unsupported notification channel: " + type);
        }
        return channel;
    }
}
