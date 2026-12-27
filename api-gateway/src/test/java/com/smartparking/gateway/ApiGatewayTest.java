package com.smartparking.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

/** Routing and access rules, with one fake backend that answers "METHOD path authorization". */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiGatewayTest {
    private static HttpServer backend;

    @Autowired
    WebTestClient client;

    @DynamicPropertySource
    static void startBackend(DynamicPropertyRegistry registry) throws IOException {
        backend = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        backend.createContext("/", exchange -> {
            byte[] body = (exchange.getRequestMethod() + " " + exchange.getRequestURI() + " "
                    + exchange.getRequestHeaders().getFirst("Authorization")).getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        backend.start();
        String url = "http://localhost:" + backend.getAddress().getPort();
        for (String service : new String[] {"PARKING", "RESERVATION", "PAYMENT"}) {
            registry.add(service + "_SERVICE_URL", () -> url);
        }
        registry.add("NOTIFICATION_SERVICE_URL", () -> "http://localhost:1"); // nothing listens here
    }

    @AfterAll
    static void stopBackend() {
        backend.stop(0);
    }

    private int status(HttpMethod method, String path, String user, String password) {
        return client.method(method).uri(path).headers(h -> {
            if (user != null) {
                h.setBasicAuth(user, password);
            }
        }).exchange().returnResult(String.class).getStatus().value();
    }

    @Test
    void availabilityIsPublic() {
        assertThat(status(HttpMethod.GET, "/api/locations/L1/availability", null, null)).isEqualTo(200);
    }

    @Test
    void onlyAdminManagesLocations() {
        assertThat(status(HttpMethod.POST, "/api/locations", null, null)).isEqualTo(401);
        assertThat(status(HttpMethod.POST, "/api/locations", "driver", "driver123")).isEqualTo(403);
        assertThat(status(HttpMethod.POST, "/api/locations", "admin", "admin123")).isEqualTo(200);
        assertThat(status(HttpMethod.POST, "/api/locations", "admin", "wrong")).isEqualTo(401);
    }

    @Test
    void driverUsesReservationsSessionsAndPayments() {
        for (String path : new String[] {"/api/reservations", "/api/sessions/P1/end", "/api/users",
                "/api/payments"}) {
            assertThat(status(HttpMethod.POST, path, "driver", "driver123")).as(path).isEqualTo(200);
            assertThat(status(HttpMethod.POST, path, null, null)).as(path).isEqualTo(401);
        }
    }

    @Test
    void stoppedServiceGives503() {
        assertThat(status(HttpMethod.GET, "/api/notifications", "driver", "driver123")).isEqualTo(503);
    }

    @Test
    void internalApiIsNotReachable() {
        assertThat(status(HttpMethod.POST, "/internal/payments", "admin", "admin123")).isEqualTo(403);
    }

    @Test
    void passwordIsNotForwarded() {
        client.get().uri("/api/payments?sessionId=P1").headers(h -> h.setBasicAuth("driver", "driver123"))
                .exchange().expectBody(String.class).isEqualTo("GET /api/payments?sessionId=P1 null");
    }
}
