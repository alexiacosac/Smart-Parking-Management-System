package com.smartparking.notification.service;

import com.smartparking.notification.channel.ChannelType;
import java.time.Instant;

public record Notification(String eventId, String type, String userId, ChannelType channel, String address,
                           String message, Instant sentAt) {
}
