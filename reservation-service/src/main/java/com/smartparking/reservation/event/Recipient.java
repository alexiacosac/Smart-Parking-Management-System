package com.smartparking.reservation.event;

import com.smartparking.reservation.domain.ChannelType;
import com.smartparking.reservation.domain.User;

/** Who has to be notified. Sent inside the event, because notification-service has no database. */
public record Recipient(String userId, String name, String email, String phone, ChannelType preferredChannel) {

    public static Recipient of(User user) {
        return new Recipient(user.getId(), user.getName(), user.getEmail(), user.getPhone(),
                user.getPreferredChannel());
    }
}
