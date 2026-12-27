package com.smartparking.reservation.service;

import com.smartparking.reservation.domain.ChannelType;
import com.smartparking.reservation.domain.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** One user for each notification channel, created only when the database is empty. */
@Component
@ConditionalOnProperty("reservation.demo-data")
public class DemoData implements CommandLineRunner {
    private final UserService service;
    private final UserRepository users;

    public DemoData(UserService service, UserRepository users) {
        this.service = service;
        this.users = users;
    }

    @Override
    public void run(String... args) {
        if (users.count() == 0) {
            service.register("Ana", "ana@example.com", "0700000001", ChannelType.EMAIL);
            service.register("Bogdan", "bogdan@example.com", "0700000002", ChannelType.SMS);
            service.register("Carla", "carla@example.com", "0700000003", ChannelType.PUSH);
        }
    }
}
