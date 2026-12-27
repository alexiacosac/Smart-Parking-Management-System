package com.smartparking.parking.web;

import com.smartparking.parking.domain.ParkingLocation;
import com.smartparking.parking.domain.ParkingSpace;
import com.smartparking.parking.domain.SpaceStatus;
import com.smartparking.parking.domain.SpaceType;
import com.smartparking.parking.event.AvailabilityDisplayObserver;
import com.smartparking.parking.event.AvailabilityView;
import com.smartparking.parking.pricing.PricingRule;
import com.smartparking.parking.service.LocationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** Public API, reached through the gateway. */
@RestController
@RequestMapping("/api/locations")
public class LocationController {

    public record CreateLocation(@NotBlank @Size(max = 100) String name, @NotBlank @Size(max = 200) String address,
                                 @NotNull PricingRule pricing) {
    }

    public record UpdateLocation(@NotBlank @Size(max = 100) String name,
                                 @NotBlank @Size(max = 200) String address) {
    }

    public record SpaceRequest(@NotBlank @Size(max = 20) String code, @NotNull SpaceType type) {
    }

    private final LocationService service;
    private final AvailabilityDisplayObserver display;

    public LocationController(LocationService service, AvailabilityDisplayObserver display) {
        this.service = service;
        this.display = display;
    }

    @GetMapping
    public List<ParkingLocation> list() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public ParkingLocation get(@PathVariable String id) {
        return service.getLocation(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ParkingLocation create(@Valid @RequestBody CreateLocation body) {
        return service.createLocation(body.name(), body.address(), body.pricing());
    }

    @PutMapping("/{id}")
    public ParkingLocation update(@PathVariable String id, @Valid @RequestBody UpdateLocation body) {
        return service.updateLocation(id, body.name(), body.address());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        service.deleteLocation(id);
    }

    @PutMapping("/{id}/pricing")
    public ParkingLocation changePricing(@PathVariable String id, @RequestBody PricingRule body) {
        return service.changePricing(id, body);
    }

    @GetMapping("/{id}/availability")
    public AvailabilityView availability(@PathVariable String id) {
        return display.snapshot(id);
    }

    /** Real-time updates (Server-Sent Events). */
    @GetMapping(path = "/{id}/availability/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter availabilityStream(@PathVariable String id) {
        return display.openDisplay(id);
    }

    @GetMapping("/{id}/spaces")
    public List<ParkingSpace> spaces(@PathVariable String id, @RequestParam(required = false) SpaceStatus status) {
        return service.getLocation(id).getSpaces().stream()
                .filter(s -> status == null || s.getStatus() == status).toList();
    }

    @PostMapping("/{id}/spaces")
    @ResponseStatus(HttpStatus.CREATED)
    public ParkingSpace addSpace(@PathVariable String id, @Valid @RequestBody SpaceRequest body) {
        return service.addSpace(id, body.code(), body.type());
    }

    @PutMapping("/{id}/spaces/{spaceId}")
    public ParkingSpace updateSpace(@PathVariable String id, @PathVariable String spaceId,
                                    @Valid @RequestBody SpaceRequest body) {
        return service.updateSpace(id, spaceId, body.code(), body.type());
    }

    @DeleteMapping("/{id}/spaces/{spaceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeSpace(@PathVariable String id, @PathVariable String spaceId) {
        service.removeSpace(id, spaceId);
    }

    @PostMapping("/{id}/spaces/{spaceId}/out-of-service")
    public ParkingSpace outOfService(@PathVariable String id, @PathVariable String spaceId) {
        return service.markOutOfService(id, spaceId);
    }

    @PostMapping("/{id}/spaces/{spaceId}/return-to-service")
    public ParkingSpace returnToService(@PathVariable String id, @PathVariable String spaceId) {
        return service.returnToService(id, spaceId);
    }
}
