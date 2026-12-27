package com.smartparking.parking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smartparking.parking.domain.ParkingLocation;
import com.smartparking.parking.domain.ParkingSpace;
import com.smartparking.parking.domain.SpaceStatus;
import com.smartparking.parking.domain.SpaceType;
import com.smartparking.parking.event.SpaceStatusChangedEvent;
import com.smartparking.parking.pricing.PricingRule;
import com.smartparking.parking.service.LocationService;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class ParkingServiceIntegrationTest {
    @Autowired
    MockMvc mvc;
    @Autowired
    LocationService service;
    @MockitoBean
    RabbitTemplate rabbitTemplate;

    ParkingLocation location;
    ParkingSpace space;

    @BeforeEach
    void createLocation() {
        location = service.createLocation("Test Parking", "Street 1", PricingRule.hourly("5", 0));
        space = service.addSpace(location.getId(), "A1", SpaceType.STANDARD);
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    @Test
    void demoDataMatchesTheDesignDocument() throws Exception {
        mvc.perform(get("/api/locations/L1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Mall Parking"))
                .andExpect(jsonPath("$.spaces[0].id").value("S1"))
                .andExpect(jsonPath("$.spaces[0].code").value("A1"));
        mvc.perform(json(post("/internal/locations/L1/cost"),
                        "{\"entryTime\":\"2026-05-04T08:00:00Z\",\"exitTime\":\"2026-05-04T10:10:00Z\"}"))
                .andExpect(jsonPath("$.cost").value(15.00));
    }

    @Test
    void secondReservationOfTheSameSpaceIsRefusedAndAvailabilityIsUpdated() throws Exception {
        String url = "/internal/spaces/" + space.getId() + "/reserve";
        mvc.perform(json(post(url), "{\"reservationId\":\"R1\"}")).andExpect(status().isOk());
        mvc.perform(json(post(url), "{\"reservationId\":\"R2\"}")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Space A1 is RESERVED - cannot reserve"));
        mvc.perform(get("/api/locations/" + location.getId() + "/availability"))
                .andExpect(jsonPath("$.available").value(0)).andExpect(jsonPath("$.reserved").value(1));
        verify(rabbitTemplate).convertAndSend(eq("parking.events"), eq("space.status-changed"),
                any(SpaceStatusChangedEvent.class));
    }

    @Test
    void onlyOneOfManySimultaneousReservationsWins() throws Exception {
        int drivers = 8;
        ExecutorService pool = Executors.newFixedThreadPool(drivers);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < drivers; i++) {
            String reservationId = "R" + i;
            results.add(pool.submit(() -> {
                start.await();
                try {
                    service.reserveSpace(space.getId(), reservationId);
                    return true;
                } catch (RuntimeException e) {
                    return false;
                }
            }));
        }
        start.countDown();
        int winners = 0;
        for (Future<Boolean> result : results) {
            winners += result.get() ? 1 : 0;
        }
        pool.shutdown();
        assertThat(winners).isEqualTo(1);
    }

    @Test
    void repeatedAndLateCallsAreHarmless() {
        String id = space.getId();
        service.reserveSpace(id, "R1");
        service.reserveSpace(id, "R1");
        service.occupySpace(id, "P1", "R1");
        assertThat(service.releaseSpace(id, "R1").getStatus()).isEqualTo(SpaceStatus.OCCUPIED);
        assertThat(service.releaseSpace(id, "P1").getStatus()).isEqualTo(SpaceStatus.AVAILABLE);
        service.reserveSpace(id, "R2");
        assertThat(service.releaseSpace(id, "P1").getStatus()).isEqualTo(SpaceStatus.RESERVED);
    }

    @Test
    void anotherDriverCannotParkOnAReservedSpace() throws Exception {
        service.reserveSpace(space.getId(), "R1");
        mvc.perform(json(post("/internal/spaces/" + space.getId() + "/occupy"), "{\"sessionId\":\"P9\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void reservationWorksWhenRabbitMqIsDown() {
        doThrow(new AmqpConnectException(new RuntimeException("down")))
                .when(rabbitTemplate).convertAndSend(any(String.class), any(String.class), any(Object.class));
        assertThat(service.reserveSpace(space.getId(), "R1").getStatus()).isEqualTo(SpaceStatus.RESERVED);
    }

    @Test
    void adminManagesLocationsSpacesAndPricing() throws Exception {
        String url = "/api/locations/" + location.getId();
        mvc.perform(json(put(url), "{\"name\":\"New\",\"address\":\"Street 2\"}"))
                .andExpect(jsonPath("$.name").value("New"));
        mvc.perform(json(put(url + "/pricing"), "{\"type\":\"FLAT_RATE\",\"flatFee\":20}"))
                .andExpect(jsonPath("$.pricing.type").value("FLAT_RATE"));
        mvc.perform(json(put(url + "/pricing"), "{\"type\":\"HOURLY\"}")).andExpect(status().isBadRequest());
        mvc.perform(json(post(url + "/spaces"), "{\"code\":\"A1\",\"type\":\"STANDARD\"}"))
                .andExpect(status().isConflict());
        String spaceUrl = url + "/spaces/" + space.getId();
        mvc.perform(json(put(spaceUrl), "{\"code\":\"E1\",\"type\":\"ELECTRIC\"}"))
                .andExpect(jsonPath("$.type").value("ELECTRIC"));
        mvc.perform(post(spaceUrl + "/out-of-service")).andExpect(jsonPath("$.status").value("OUT_OF_SERVICE"));
        mvc.perform(post(spaceUrl + "/return-to-service")).andExpect(jsonPath("$.status").value("AVAILABLE"));
        service.reserveSpace(space.getId(), "R1");
        mvc.perform(delete(url)).andExpect(status().isConflict());
        mvc.perform(delete(spaceUrl)).andExpect(status().isConflict());
        service.releaseSpace(space.getId(), "R1");
        mvc.perform(delete(spaceUrl)).andExpect(status().isNoContent());
        mvc.perform(delete(url)).andExpect(status().isNoContent());
        mvc.perform(get(url)).andExpect(status().isNotFound());
    }

    @Test
    void invalidInputIsRejected() throws Exception {
        mvc.perform(json(post("/api/locations"), "{\"name\":\"\"}")).andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/locations"), "not json")).andExpect(status().isBadRequest());
    }
}
