package com.smartparking.gateway;

import io.netty.resolver.DefaultAddressResolverGroup;
import java.net.ConnectException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import org.springframework.cloud.gateway.config.HttpClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.server.WebExceptionHandler;
import reactor.core.publisher.Mono;

/** How the gateway behaves when a service was restarted or is down. */
@Configuration
public class BackendConfig {

    /** Uses the DNS cache of the JVM (2 seconds, see Dockerfile); the default would keep old addresses for minutes. */
    @Bean
    HttpClientCustomizer jvmDnsResolver() {
        return client -> client.resolver(DefaultAddressResolverGroup.INSTANCE);
    }

    @Bean
    @Order(-2) // before the default handler, which would answer 500
    WebExceptionHandler serviceUnavailable() {
        return (exchange, error) -> {
            ServerHttpResponse response = exchange.getResponse();
            if (response.isCommitted()
                    || !(error instanceof ConnectException || error instanceof UnknownHostException)) {
                return Mono.error(error);
            }
            response.setStatusCode(HttpStatus.SERVICE_UNAVAILABLE);
            response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
            byte[] body = ("{\"status\":503,\"error\":\"Service Unavailable\","
                    + "\"message\":\"The service is not available, please try again\"}").getBytes(StandardCharsets.UTF_8);
            return response.writeWith(Mono.just(response.bufferFactory().wrap(body)));
        };
    }
}
