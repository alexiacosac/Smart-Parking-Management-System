package com.smartparking.reservation.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** REST client for parking-service, the owner of spaces and pricing. */
@Component
public class ParkingClient {
    private static final Logger log = LoggerFactory.getLogger(ParkingClient.class);
    private final RestCaller rest;

    private record CostResponse(BigDecimal cost) {
    }

    public ParkingClient(@Value("${services.parking-url}") String url, RestClient.Builder builder,
                         ObjectMapper objectMapper) {
        this.rest = new RestCaller("parking-service", url, builder, objectMapper);
    }

    public SpaceInfo reserve(String spaceId, String reservationId) {
        return rest.post("/internal/spaces/{id}/reserve", spaceId,
                Map.of("reservationId", reservationId), SpaceInfo.class);
    }

    public SpaceInfo occupy(String spaceId, String sessionId, String reservationId) {
        Map<String, String> body = new HashMap<>();
        body.put("sessionId", sessionId);
        body.put("reservationId", reservationId); // null without a reservation
        return rest.post("/internal/spaces/{id}/occupy", spaceId, body, SpaceInfo.class);
    }

    /** Frees the space only if this reservation or session still holds it, so it is safe to repeat. */
    public void release(String spaceId, String holder) {
        rest.post("/internal/spaces/{id}/release", spaceId, Map.of("holder", holder), SpaceInfo.class);
    }

    /** Compensation: undo a hold after a later step failed. */
    public void tryRelease(String spaceId, String holder) {
        try {
            release(spaceId, holder);
        } catch (RuntimeException e) {
            log.error("Could not release space {} held by {}", spaceId, holder, e);
        }
    }

    public BigDecimal calculateCost(String locationId, Instant entryTime, Instant exitTime) {
        return rest.post("/internal/locations/{id}/cost", locationId,
                Map.of("entryTime", entryTime, "exitTime", exitTime), CostResponse.class).cost();
    }
}
