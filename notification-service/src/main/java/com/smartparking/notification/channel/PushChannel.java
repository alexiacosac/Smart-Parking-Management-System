package com.smartparking.notification.channel;

import com.smartparking.notification.event.Recipient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Simulated: writes to the log instead of calling a real push provider. */
@Component
public class PushChannel implements NotificationChannel {
    private static final Logger log = LoggerFactory.getLogger(PushChannel.class);

    @Override
    public ChannelType type() {
        return ChannelType.PUSH;
    }

    @Override
    public String send(Recipient user, String message) {
        log.info("[PUSH to {}] {}", user.userId(), message);
        return user.userId();
    }
}
