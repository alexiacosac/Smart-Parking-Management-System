package com.smartparking.notification.event;

import com.smartparking.notification.channel.ChannelType;

public record Recipient(String userId, String name, String email, String phone, ChannelType preferredChannel) {
}
