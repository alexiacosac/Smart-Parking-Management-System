package com.smartparking.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.smartparking.notification.channel.ChannelType;
import com.smartparking.notification.event.ParkingEventConsumer;
import com.smartparking.notification.service.Notification;
import com.smartparking.notification.service.NotificationLog;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** Messages exactly as the other services publish them. */
@SpringBootTest
class NotificationServiceTest {
    @Autowired
    ParkingEventConsumer consumer;
    @Autowired
    NotificationLog log;

    private void receive(String routingKey, String json) throws Exception {
        MessageProperties properties = new MessageProperties();
        properties.setReceivedRoutingKey(routingKey);
        consumer.receive(new Message(json.getBytes(StandardCharsets.UTF_8), properties));
    }

    private static String recipient(String id, String channel) {
        return "\"recipient\":{\"userId\":\"" + id + "\",\"name\":\"Ana\",\"email\":\"ana@example.com\","
                + "\"phone\":\"0700000001\",\"preferredChannel\":\"" + channel + "\"}";
    }

    @Test
    void reservationCreatedGoesToThePreferredChannelOnlyOnce() throws Exception {
        String json = "{\"eventId\":\"e1\",\"occurredAt\":\"2026-05-04T07:00:00Z\"," + recipient("T1", "EMAIL")
                + ",\"reservationId\":\"R1\",\"spaceId\":\"S1\",\"spaceCode\":\"A1\",\"expiresAt\":\"2026-05-04T07:15:00Z\"}";
        receive("reservation.created", json);
        receive("reservation.created", json);
        assertThat(log.find("T1")).hasSize(1);
        Notification sent = log.find("T1").get(0);
        assertThat(sent.message()).isEqualTo("Space A1 is reserved for you until 10:15");
        assertThat(sent.address()).isEqualTo("ana@example.com");
    }

    @Test
    void expiredAndCompletedAreSent() throws Exception {
        receive("reservation.expired", "{\"eventId\":\"e2\"," + recipient("T2", "SMS")
                + ",\"reservationId\":\"R1\",\"spaceCode\":\"A1\"}");
        receive("session.completed", "{\"eventId\":\"e3\"," + recipient("T2", "PUSH")
                + ",\"sessionId\":\"P1\",\"spaceCode\":\"A1\",\"durationMinutes\":130,\"cost\":15.00}");
        assertThat(log.find("T2")).extracting(Notification::message).containsExactly(
                "Session ended: 130 min, paid 15.00 RON", "Your reservation R1 for space A1 has expired");
        assertThat(log.find("T2")).extracting(Notification::channel)
                .containsExactly(ChannelType.PUSH, ChannelType.SMS);
    }

    @Test
    void spaceStatusAndUnknownEventsAreIgnored() throws Exception {
        int before = log.find(null).size();
        receive("space.status-changed", "{\"eventId\":\"e4\",\"spaceId\":\"S1\",\"newStatus\":\"RESERVED\"}");
        receive("something.new", "{}");
        assertThat(log.find(null)).hasSize(before);
    }

    @Test
    void brokenMessageIsRejected() {
        assertThatThrownBy(() -> receive("reservation.created", "not json")).isInstanceOf(Exception.class);
    }
}
