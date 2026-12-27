package com.smartparking.payment.processor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.smartparking.payment.domain.PaymentMethod;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class PaymentProcessorFactoryTest {
    private final PaymentProcessorFactory factory = new PaymentProcessorFactory(List.of(new CardPaymentProcessor(),
            new WalletPaymentProcessor(new BigDecimal("100")), new CashPaymentProcessor()));

    @Test
    void createsTheRightProcessor() {
        assertThat(factory.create(PaymentMethod.CARD)).isInstanceOf(CardPaymentProcessor.class);
        assertThat(factory.create(PaymentMethod.WALLET)).isInstanceOf(WalletPaymentProcessor.class);
        assertThat(factory.create(PaymentMethod.CASH)).isInstanceOf(CashPaymentProcessor.class);
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new PaymentProcessorFactory(List.of()).create(PaymentMethod.CARD));
    }

    @Test
    void walletDeclinesAboveItsBalance() {
        PaymentProcessor wallet = factory.create(PaymentMethod.WALLET);
        assertThat(wallet.process(new BigDecimal("100.00"), "P1").approved()).isTrue();
        assertThat(wallet.process(new BigDecimal("100.01"), "P1").approved()).isFalse();
    }
}
