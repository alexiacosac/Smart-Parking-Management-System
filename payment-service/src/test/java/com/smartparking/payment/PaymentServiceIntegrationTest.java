package com.smartparking.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smartparking.payment.domain.Payment;
import com.smartparking.payment.domain.PaymentMethod;
import com.smartparking.payment.domain.PaymentStatus;
import com.smartparking.payment.service.PaymentService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class PaymentServiceIntegrationTest {
    @Autowired
    MockMvc mvc;
    @Autowired
    PaymentService service;

    @Test
    void declinedPaymentCanBeRetriedAndIsThenChargedOnlyOnce() {
        BigDecimal amount = new BigDecimal("150.00");
        assertThat(service.pay("P1", amount, PaymentMethod.WALLET).getStatus()).isEqualTo(PaymentStatus.DECLINED);
        Payment paid = service.pay("P1", amount, PaymentMethod.CARD);
        assertThat(paid.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(service.pay("P1", amount, PaymentMethod.CASH).getId()).isEqualTo(paid.getId());
        assertThat(service.find("P1")).hasSize(2);
    }

    @Test
    void restApi() throws Exception {
        mvc.perform(post("/internal/payments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sessionId\":\"P2\",\"amount\":15.00,\"method\":\"CARD\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUCCESS"));
        mvc.perform(get("/api/payments?sessionId=P2")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/payments/none")).andExpect(status().isNotFound());
        mvc.perform(post("/internal/payments").contentType(MediaType.APPLICATION_JSON)
                .content("{\"sessionId\":\"P2\",\"amount\":-1,\"method\":\"CARD\"}")).andExpect(status().isBadRequest());
    }
}
