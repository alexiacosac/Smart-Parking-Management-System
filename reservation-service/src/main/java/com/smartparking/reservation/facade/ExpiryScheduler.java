package com.smartparking.reservation.facade;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ExpiryScheduler {
    private final ParkingFacade facade;

    public ExpiryScheduler(ParkingFacade facade) {
        this.facade = facade;
    }

    @Scheduled(fixedDelayString = "${reservation.expiry-check}")
    void expireReservations() {
        facade.expireReservations();
    }
}
