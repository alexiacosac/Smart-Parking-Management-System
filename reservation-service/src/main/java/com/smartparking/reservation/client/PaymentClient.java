package com.smartparking.reservation.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartparking.reservation.domain.ParkingSession;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** REST client for payment-service. */
@Component
public class PaymentClient {
    private final RestCaller rest;

    public PaymentClient(@Value("${services.payment-url}") String url, RestClient.Builder builder,
                         ObjectMapper objectMapper) {
        this.rest = new RestCaller("payment-service", url, builder, objectMapper);
    }

    /** payment-service charges a session at most once, so a retry never pays twice. */
    public Payment pay(ParkingSession session, PaymentMethod method) {
        return rest.post("/internal/payments", "", Map.of(
                "sessionId", session.getId(), "amount", session.getCost(), "method", method), Payment.class);
    }
}
