package com.smartparking.reservation.web;

import com.smartparking.reservation.domain.Reservation;
import com.smartparking.reservation.facade.ParkingFacade;
import com.smartparking.reservation.service.ReservationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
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
@RequestMapping("/api/reservations")
public class ReservationController {

    public record ReserveRequest(@NotBlank String userId, @NotBlank String spaceId) {
    }

    private final ParkingFacade facade;
    private final ReservationService reservations;

    public ReservationController(ParkingFacade facade, ReservationService reservations) {
        this.facade = facade;
        this.reservations = reservations;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Reservation reserve(@Valid @RequestBody ReserveRequest body) {
        return facade.reserveSpace(body.userId(), body.spaceId());
    }

    @PostMapping("/{id}/cancel")
    public Reservation cancel(@PathVariable String id) {
        return facade.cancelReservation(id);
    }

    @GetMapping
    public List<Reservation> list(@RequestParam(required = false) String userId) {
        return reservations.find(userId);
    }

    @GetMapping("/{id}")
    public Reservation get(@PathVariable String id) {
        return reservations.getReservation(id);
    }
}
