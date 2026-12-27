package com.smartparking.notification.channel;

import com.smartparking.notification.event.Recipient;

public interface NotificationChannel {
    ChannelType type();

    /** Sends the message (simulated) and returns the address it was sent to. */
    String send(Recipient user, String message);
}
