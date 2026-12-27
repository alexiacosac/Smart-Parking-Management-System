package com.smartparking.parking.web;

import com.smartparking.parking.domain.ParkingSpace;
import com.smartparking.parking.domain.SpaceStatus;
import com.smartparking.parking.service.LocationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Service-to-service API used by reservation-service. The gateway has no route to /internal. */
@RestController
@RequestMapping("/internal")
public class InternalController {

    public record ReserveRequest(@NotBlank String reservationId) {
    }

    public record OccupyRequest(@NotBlank String sessionId, String reservationId) {
    }

    public record ReleaseRequest(@NotBlank String holder) {
    }

    public record CostRequest(@NotNull Instant entryTime, @NotNull Instant exitTime) {
    }

    public record CostResponse(BigDecimal cost) {
    }

    public record SpaceResponse(String id, String code, SpaceStatus status, String locationId) {
        static SpaceResponse of(ParkingSpace space) {
            return new SpaceResponse(space.getId(), space.getCode(), space.getStatus(), space.getLocation().getId());
        }
    }

    private final LocationService service;

    public InternalController(LocationService service) {
        this.service = service;
    }

    @PostMapping("/spaces/{id}/reserve")
    public SpaceResponse reserve(@PathVariable String id, @Valid @RequestBody ReserveRequest body) {
        return SpaceResponse.of(service.reserveSpace(id, body.reservationId()));
    }

    @PostMapping("/spaces/{id}/occupy")
    public SpaceResponse occupy(@PathVariable String id, @Valid @RequestBody OccupyRequest body) {
        return SpaceResponse.of(service.occupySpace(id, body.sessionId(), body.reservationId()));
    }

    @PostMapping("/spaces/{id}/release")
    public SpaceResponse release(@PathVariable String id, @Valid @RequestBody ReleaseRequest body) {
        return SpaceResponse.of(service.releaseSpace(id, body.holder()));
    }

    @PostMapping("/locations/{id}/cost")
    public CostResponse cost(@PathVariable String id, @Valid @RequestBody CostRequest body) {
        return new CostResponse(service.calculateCost(id, body.entryTime(), body.exitTime()));
    }
}
