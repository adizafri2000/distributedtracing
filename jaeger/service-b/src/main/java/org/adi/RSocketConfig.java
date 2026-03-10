package org.adi;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.rsocket.RSocketRequester;
import org.springframework.messaging.rsocket.RSocketStrategies;

/**
 * Configures the RSocket client used by Service B to call Service C.
 *
 * <p>RSocket is a binary, multiplexed protocol designed for reactive streams.
 * Here we use it over TCP to demonstrate that distributed tracing works across
 * non-HTTP protocols as well as HTTP.
 *
 * <p>The host and port are injected from environment variables in Docker
 * ({@code SERVICE_C_HOST} / {@code SERVICE_C_PORT}) or from
 * {@code application.yml} defaults when running locally.
 */
@Configuration
public class RSocketConfig {

    @Value("${service.c.host:localhost}")
    private String serviceCHost;

    @Value("${service.c.port:7000}")
    private int serviceCPort;

    @Bean
    public RSocketRequester rSocketRequester(RSocketRequester.Builder builder, RSocketStrategies strategies) {
        return builder
                .rsocketStrategies(strategies)
                .tcp(serviceCHost, serviceCPort);
    }
}
