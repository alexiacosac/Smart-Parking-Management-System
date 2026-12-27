package com.smartparking.notification.channel;

import com.smartparking.notification.event.Recipient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Simulated: writes to the log instead of calling a real SMTP provider. */
@Component
public class EmailChannel implements NotificationChannel {
    private static final Logger log = LoggerFactory.getLogger(EmailChannel.class);

    @Override
    public ChannelType type() {
        return ChannelType.EMAIL;
    }

    @Override
    public String send(Recipient user, String message) {
        log.info("[EMAIL to {}] {}", user.email(), message);
        return user.email();
    }
}
