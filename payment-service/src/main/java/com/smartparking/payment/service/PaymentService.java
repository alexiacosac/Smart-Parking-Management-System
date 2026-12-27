package com.smartparking.payment.service;

import com.smartparking.payment.domain.Payment;
import com.smartparking.payment.domain.PaymentMethod;
import com.smartparking.payment.domain.PaymentRepository;
import com.smartparking.payment.domain.PaymentStatus;
import com.smartparking.payment.processor.PaymentProcessorFactory;
import com.smartparking.payment.processor.PaymentResult;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {
    private final PaymentRepository payments;
    private final PaymentProcessorFactory factory;
    private final JdbcTemplate jdbc;

    public PaymentService(PaymentRepository payments, PaymentProcessorFactory factory, JdbcTemplate jdbc) {
        this.payments = payments;
        this.factory = factory;
        this.jdbc = jdbc;
    }

    /** Idempotent: a session that was already paid is not charged again, its payment is returned. */
    @Transactional
    public Payment pay(String sessionId, BigDecimal amount, PaymentMethod method) {
        lockSession(sessionId);
        Optional<Payment> paid = payments.findFirstBySessionIdAndStatus(sessionId, PaymentStatus.SUCCESS);
        if (paid.isPresent()) {
            return paid.get();
        }
        PaymentResult result = factory.create(method).process(amount, sessionId);
        String id = "PAY" + jdbc.queryForObject("select nextval('payment_seq')", Long.class);
        return payments.save(new Payment(id, sessionId, amount, method, result));
    }

    public List<Payment> find(String sessionId) {
        return sessionId == null ? payments.findAllByOrderByCreatedAtDesc()
                : payments.findBySessionIdOrderByCreatedAtDesc(sessionId);
    }

    public Payment getPayment(String id) {
        return payments.findById(id).orElseThrow(() -> new NotFoundException("Payment " + id + " not found"));
    }

    /** Two simultaneous requests for the same session wait for each other on this row. */
    private void lockSession(String sessionId) {
        jdbc.update("insert into payment_lock (session_id) values (?) on conflict do nothing", sessionId);
        jdbc.queryForObject("select session_id from payment_lock where session_id = ? for update",
                String.class, sessionId);
    }
}
