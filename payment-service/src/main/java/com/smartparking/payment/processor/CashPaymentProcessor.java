package com.smartparking.payment.processor;

import com.smartparking.payment.domain.PaymentMethod;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

/** Simulated cash payment at the exit: always approves. */
@Component
public class CashPaymentProcessor implements PaymentProcessor {

    @Override
    public PaymentMethod method() {
        return PaymentMethod.CASH;
    }

    @Override
    public PaymentResult process(BigDecimal amount, String reference) {
        return PaymentResult.approved("CASH");
    }
}
