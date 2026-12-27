package com.smartparking.payment.processor;

import com.smartparking.payment.domain.PaymentMethod;
import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Simulated wallet: declines amounts above a fixed balance, which lets us show a failed payment. */
@Component
public class WalletPaymentProcessor implements PaymentProcessor {
    private final BigDecimal balance;

    public WalletPaymentProcessor(@Value("${payment.wallet-balance}") BigDecimal balance) {
        this.balance = balance;
    }

    @Override
    public PaymentMethod method() {
        return PaymentMethod.WALLET;
    }

    @Override
    public PaymentResult process(BigDecimal amount, String reference) {
        return amount.compareTo(balance) > 0 ? PaymentResult.declined("insufficient wallet balance")
                : PaymentResult.approved("WALLET");
    }
}
