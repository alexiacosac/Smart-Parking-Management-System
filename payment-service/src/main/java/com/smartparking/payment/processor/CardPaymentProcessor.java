package com.smartparking.payment.processor;

import com.smartparking.payment.domain.PaymentMethod;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

/** Simulated card terminal: always approves. */
@Component
public class CardPaymentProcessor implements PaymentProcessor {

    @Override
    public PaymentMethod method() {
        return PaymentMethod.CARD;
    }

    @Override
    public PaymentResult process(BigDecimal amount, String reference) {
        return PaymentResult.approved("CARD");
    }
}
