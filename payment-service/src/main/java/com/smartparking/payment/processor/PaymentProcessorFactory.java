package com.smartparking.payment.processor;

import com.smartparking.payment.domain.PaymentMethod;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Factory Method pattern: callers ask for a method and get a processor, never a concrete class. */
@Component
public class PaymentProcessorFactory {
    private final Map<PaymentMethod, PaymentProcessor> processors = new EnumMap<>(PaymentMethod.class);

    public PaymentProcessorFactory(List<PaymentProcessor> available) {
        available.forEach(p -> processors.put(p.method(), p));
    }

    public PaymentProcessor create(PaymentMethod method) {
        PaymentProcessor processor = processors.get(method);
        if (processor == null) {
            throw new IllegalArgumentException("Unsupported payment method: " + method);
        }
        return processor;
    }
}
