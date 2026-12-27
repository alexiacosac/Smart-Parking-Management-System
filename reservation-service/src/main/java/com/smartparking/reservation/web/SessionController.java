package com.smartparking.reservation.web;

import com.smartparking.reservation.client.PaymentMethod;
import com.smartparking.reservation.domain.ParkingSession;
import com.smartparking.reservation.facade.ParkingFacade;
import com.smartparking.reservation.facade.Receipt;
import com.smartparking.reservation.service.SessionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sessions")
public class SessionController {

    /** entryTime is optional (default: now). It allows a demo of a long stay without waiting. */
    public record StartRequest(@NotBlank String userId, @NotBlank String spaceId, Instant entryTime) {
    }

    /** exitTime is optional (default: now). */
    public record EndRequest(@NotNull PaymentMethod method, Instant exitTime) {
    }

    private final ParkingFacade facade;
    private final SessionService sessions;

    public SessionController(ParkingFacade facade, SessionService sessions) {
        this.facade = facade;
        this.sessions = sessions;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ParkingSession start(@Valid @RequestBody StartRequest body) {
        return facade.startSession(body.userId(), body.spaceId(), orNow(body.entryTime()));
    }

    @PostMapping("/{id}/end")
    public Receipt endAndPay(@PathVariable String id, @Valid @RequestBody EndRequest body) {
        return facade.endSessionAndPay(id, body.method(), orNow(body.exitTime()));
    }

    @GetMapping
    public List<ParkingSession> list(@RequestParam(required = false) String userId) {
        return sessions.find(userId);
    }

    @GetMapping("/{id}")
    public ParkingSession get(@PathVariable String id) {
        return sessions.getSession(id);
    }

    private static Instant orNow(Instant time) {
        return time == null ? Instant.now() : time;
    }
}
