package com.smartparking.notification.channel;

import com.smartparking.notification.event.Recipient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Simulated: writes to the log instead of calling a real SMS provider. */
@Component
public class SmsChannel implements NotificationChannel {
    private static final Logger log = LoggerFactory.getLogger(SmsChannel.class);

    @Override
    public ChannelType type() {
        return ChannelType.SMS;
    }

    @Override
    public String send(Recipient user, String message) {
        log.info("[SMS to {}] {}", user.phone(), message);
        return user.phone();
    }
}
