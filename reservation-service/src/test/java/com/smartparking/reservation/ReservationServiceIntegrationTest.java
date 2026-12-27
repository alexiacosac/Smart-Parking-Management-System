package com.smartparking.reservation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.smartparking.reservation.client.ParkingClient;
import com.smartparking.reservation.client.Payment;
import com.smartparking.reservation.client.PaymentClient;
import com.smartparking.reservation.client.PaymentMethod;
import com.smartparking.reservation.client.ServiceUnavailableException;
import com.smartparking.reservation.client.SpaceInfo;
import com.smartparking.reservation.domain.Reservation;
import com.smartparking.reservation.domain.ReservationStatus;
import com.smartparking.reservation.domain.SessionStatus;
import com.smartparking.reservation.event.ReservationCreatedEvent;
import com.smartparking.reservation.event.ReservationExpiredEvent;
import com.smartparking.reservation.event.SessionCompletedEvent;
import com.smartparking.reservation.service.ConflictException;
import com.smartparking.reservation.service.ReservationService;
import com.smartparking.reservation.service.SessionService;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class ReservationServiceIntegrationTest {
    private static final SpaceInfo SPACE = new SpaceInfo("S1", "A1", "RESERVED", "L1");

    @Autowired
    MockMvc mvc;
    @Autowired
    ReservationService reservations;
    @Autowired
    SessionService sessions;
    @MockitoBean
    ParkingClient parking;
    @MockitoBean
    PaymentClient payments;
    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @BeforeEach
    void parkingServiceAnswers() {
        when(parking.reserve(anyString(), anyString())).thenReturn(SPACE);
        when(parking.occupy(anyString(), anyString(), any())).thenReturn(SPACE);
        when(parking.calculateCost(anyString(), any(), any())).thenReturn(new BigDecimal("15.00"));
    }

    private ResultActions send(String url, String body) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String idOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private void paymentAnswers(Payment.Status status, PaymentMethod method) {
        when(payments.pay(any(), eq(method))).thenReturn(new Payment("PAY1", "P1", new BigDecimal("15.00"), method,
                status, status == Payment.Status.SUCCESS ? "CARD-1a2b" : null, "insufficient balance"));
    }

    private void verifyEvents(int count, Class<?> type) {
        verify(rabbitTemplate, times(count)).convertAndSend(eq("parking.events"), anyString(), any(type));
    }

    @Test
    void reservationIsHeldForFifteenMinutesAndPublished() throws Exception {
        ResultActions result = send("/api/reservations", "{\"userId\":\"U1\",\"spaceId\":\"S1\"}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("ACTIVE"));
        Reservation reservation = reservations.getReservation(idOf(result));
        assertThat(Duration.between(reservation.getCreatedAt(), reservation.getExpiresAt()))
                .isEqualTo(Duration.ofMinutes(15));
        verifyEvents(1, ReservationCreatedEvent.class);
    }

    @Test
    void unavailableSpaceGives409AndNoReservation() throws Exception {
        when(parking.reserve(anyString(), anyString()))
                .thenThrow(new ConflictException("Space A1 is RESERVED - cannot reserve"));
        send("/api/reservations", "{\"userId\":\"U1\",\"spaceId\":\"S1\"}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Space A1 is RESERVED - cannot reserve"));
        verifyEvents(0, ReservationCreatedEvent.class);
    }

    @Test
    void timeoutWhileReservingIsCompensated() throws Exception {
        when(parking.reserve(anyString(), anyString()))
                .thenThrow(new ServiceUnavailableException("parking-service", null));
        send("/api/reservations", "{\"userId\":\"U1\",\"spaceId\":\"S1\"}").andExpect(status().isServiceUnavailable());
        verify(parking).tryRelease(eq("S1"), startsWith("R"));
    }

    @Test
    void cancelledReservationCannotBeCancelledAgain() {
        Reservation reservation = reservations.reserve("U1", "S2", Instant.now());
        assertThat(reservations.cancel(reservation.getId()).getStatus()).isEqualTo(ReservationStatus.CANCELLED);
        verify(parking).release("S2", reservation.getId());
        assertThat(org.assertj.core.api.Assertions.catchThrowable(() -> reservations.cancel(reservation.getId())))
                .isInstanceOf(ConflictException.class).hasMessageContaining("is CANCELLED - cannot cancel");
    }

    @Test
    void overdueReservationExpiresAndTheUserIsNotified() {
        Instant now = Instant.now();
        Reservation old = reservations.reserve("U2", "S3", now.minus(Duration.ofMinutes(16)));
        Reservation fresh = reservations.reserve("U2", "S4", now);
        assertThat(reservations.expireOverdue(now)).extracting(Reservation::getId).containsExactly(old.getId());
        assertThat(reservations.getReservation(old.getId()).getStatus()).isEqualTo(ReservationStatus.EXPIRED);
        assertThat(reservations.getReservation(fresh.getId()).getStatus()).isEqualTo(ReservationStatus.ACTIVE);
        verify(parking).release("S3", old.getId());
        verifyEvents(1, ReservationExpiredEvent.class);
    }

    @Test
    void expiryIsRetriedWhenParkingServiceIsDown() {
        Instant now = Instant.now();
        Reservation old = reservations.reserve("U2", "S3", now.minus(Duration.ofMinutes(16)));
        doThrow(new ServiceUnavailableException("parking-service", null)).when(parking).release("S3", old.getId());
        assertThat(reservations.expireOverdue(now)).isEmpty();
        assertThat(reservations.getReservation(old.getId()).getStatus()).isEqualTo(ReservationStatus.ACTIVE);
        org.mockito.Mockito.doNothing().when(parking).release("S3", old.getId());
        assertThat(reservations.expireOverdue(now)).hasSize(1);
    }

    @Test
    void reserveParkAndPay() throws Exception {
        paymentAnswers(Payment.Status.SUCCESS, PaymentMethod.CARD);
        Reservation reservation = reservations.reserve("U1", "S5", Instant.now());
        String id = idOf(send("/api/sessions", "{\"userId\":\"U1\",\"spaceId\":\"S5\"}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.reservationId").value(reservation.getId())));
        assertThat(reservations.getReservation(reservation.getId()).getStatus()).isEqualTo(ReservationStatus.COMPLETED);

        send("/api/sessions/" + id + "/end", "{\"method\":\"CARD\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.cost").value(15.00)).andExpect(jsonPath("$.paymentStatus").value("SUCCESS"))
                .andExpect(jsonPath("$.transactionId").value("CARD-1a2b"));
        verify(parking).release("S5", id);
        verifyEvents(1, SessionCompletedEvent.class);
        send("/api/sessions/" + id + "/end", "{\"method\":\"CARD\"}").andExpect(status().isConflict());
    }

    @Test
    void declinedPaymentKeepsTheSpaceOccupiedUntilARetrySucceeds() throws Exception {
        paymentAnswers(Payment.Status.DECLINED, PaymentMethod.WALLET);
        paymentAnswers(Payment.Status.SUCCESS, PaymentMethod.CARD);
        String id = sessions.start("U1", "S6", Instant.now().minus(Duration.ofMinutes(130))).getId();
        verify(parking).occupy(eq("S6"), eq(id), isNull());

        send("/api/sessions/" + id + "/end", "{\"method\":\"WALLET\"}").andExpect(status().isPaymentRequired());
        assertThat(sessions.getSession(id).getStatus()).isEqualTo(SessionStatus.UNPAID);
        verify(parking, never()).release(anyString(), anyString());
        verifyEvents(0, SessionCompletedEvent.class);

        send("/api/sessions/" + id + "/end", "{\"method\":\"CARD\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.durationMinutes").value(130));
        verify(parking, times(1)).calculateCost(anyString(), any(), any());
        verify(parking).release("S6", id);
    }

    @Test
    void invalidRequestsAreRejected() throws Exception {
        send("/api/reservations", "{\"userId\":\"U1\"}").andExpect(status().isBadRequest());
        send("/api/reservations", "{\"userId\":\"U99\",\"spaceId\":\"S1\"}").andExpect(status().isNotFound());
        send("/api/sessions", "{\"userId\":\"U1\",\"spaceId\":\"S1\",\"entryTime\":\"2999-01-01T00:00:00Z\"}")
                .andExpect(status().isBadRequest());
        send("/api/users", "{\"name\":\"X\",\"email\":\"no\",\"phone\":\"1\",\"preferredChannel\":\"SMS\"}")
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/users/U1")).andExpect(jsonPath("$.preferredChannel").value("EMAIL"));
    }
}
