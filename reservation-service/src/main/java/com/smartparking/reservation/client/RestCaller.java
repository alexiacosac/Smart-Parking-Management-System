package com.smartparking.reservation.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartparking.reservation.service.ConflictException;
import com.smartparking.reservation.service.NotFoundException;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Synchronous REST call to another service; translates its errors to our exceptions. */
class RestCaller {
    private final String service;
    private final RestClient client;
    private final ObjectMapper objectMapper;

    RestCaller(String service, String baseUrl, RestClient.Builder builder, ObjectMapper objectMapper) {
        this.service = service;
        this.client = builder.baseUrl(baseUrl).build();
        this.objectMapper = objectMapper;
    }

    <T> T post(String path, String id, Object body, Class<T> responseType) {
        try {
            return client.post().uri(path, id).contentType(MediaType.APPLICATION_JSON).body(body)
                    .retrieve().body(responseType);
        } catch (HttpClientErrorException.NotFound e) {
            throw new NotFoundException(messageOf(e));
        } catch (HttpClientErrorException.Conflict e) {
            throw new ConflictException(messageOf(e));
        } catch (HttpClientErrorException.BadRequest e) {
            throw new IllegalArgumentException(messageOf(e));
        } catch (RestClientException e) { // timeout, connection refused, 5xx
            throw new ServiceUnavailableException(service, e);
        }
    }

    private String messageOf(HttpClientErrorException e) {
        try {
            JsonNode body = objectMapper.readTree(e.getResponseBodyAsByteArray());
            return body.path("message").asText(e.getMessage());
        } catch (IOException notJson) {
            return e.getMessage();
        }
    }
}
