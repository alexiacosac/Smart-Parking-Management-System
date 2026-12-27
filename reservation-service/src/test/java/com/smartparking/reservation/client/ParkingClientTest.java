package com.smartparking.reservation.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartparking.reservation.service.ConflictException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** The HTTP contract with parking-service. */
class ParkingClientTest {
    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final ParkingClient client = new ParkingClient("http://parking", builder, new ObjectMapper());

    @Test
    void reservesASpace() {
        server.expect(requestTo("http://parking/internal/spaces/S1/reserve"))
                .andExpect(content().json("{\"reservationId\":\"R1\"}"))
                .andRespond(withSuccess("{\"id\":\"S1\",\"code\":\"A1\",\"status\":\"RESERVED\",\"locationId\":\"L1\"}",
                        MediaType.APPLICATION_JSON));
        assertThat(client.reserve("S1", "R1").code()).isEqualTo("A1");
    }

    @Test
    void conflictKeepsTheOriginalMessage() {
        server.expect(requestTo("http://parking/internal/spaces/S1/reserve"))
                .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"message\":\"Space A1 is RESERVED - cannot reserve\"}"));
        assertThatThrownBy(() -> client.reserve("S1", "R2")).isInstanceOf(ConflictException.class)
                .hasMessage("Space A1 is RESERVED - cannot reserve");
    }

    @Test
    void serverErrorMeansUnavailable() {
        server.expect(requestTo("http://parking/internal/spaces/S1/release")).andRespond(withServerError());
        assertThatThrownBy(() -> client.release("S1", "R1")).isInstanceOf(ServiceUnavailableException.class);
    }
}
