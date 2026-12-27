package com.smartparking.payment.processor;

import com.smartparking.payment.domain.PaymentMethod;
import java.math.BigDecimal;

public interface PaymentProcessor {
    PaymentMethod method();

    PaymentResult process(BigDecimal amount, String reference);
}
