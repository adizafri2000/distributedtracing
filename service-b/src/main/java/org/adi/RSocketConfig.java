package org.adi;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.rsocket.RSocketRequester;
import org.springframework.messaging.rsocket.RSocketStrategies;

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
