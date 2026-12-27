package com.smartparking.payment.domain;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, String> {
    List<Payment> findAllByOrderByCreatedAtDesc();

    List<Payment> findBySessionIdOrderByCreatedAtDesc(String sessionId);

    Optional<Payment> findFirstBySessionIdAndStatus(String sessionId, PaymentStatus status);
}
