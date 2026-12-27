package com.smartparking.payment.web;

import com.smartparking.payment.domain.Payment;
import com.smartparking.payment.domain.PaymentMethod;
import com.smartparking.payment.service.PaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PaymentController {

    public record PaymentRequest(@NotBlank String sessionId, @NotNull @PositiveOrZero BigDecimal amount,
                                 @NotNull PaymentMethod method) {
    }

    private final PaymentService service;

    public PaymentController(PaymentService service) {
        this.service = service;
    }

    /** Called only by reservation-service; the gateway has no route to /internal. */
    @PostMapping("/internal/payments")
    public Payment pay(@Valid @RequestBody PaymentRequest body) {
        return service.pay(body.sessionId(), body.amount(), body.method());
    }

    @GetMapping("/api/payments")
    public List<Payment> list(@RequestParam(required = false) String sessionId) {
        return service.find(sessionId);
    }

    @GetMapping("/api/payments/{id}")
    public Payment get(@PathVariable String id) {
        return service.getPayment(id);
    }
}
