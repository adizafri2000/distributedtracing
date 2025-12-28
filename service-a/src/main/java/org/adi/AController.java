package org.adi;

import io.micrometer.tracing.Tracer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@RestController
public class AController {

    private static final Logger log = LoggerFactory.getLogger(AController.class);
    private final RestTemplate restTemplate;
    private final Tracer tracer;

    @Value("${service.b.url:http://localhost:8082}")
    private String serviceBUrl;

    public AController(RestTemplateBuilder restTemplateBuilder, Tracer tracer) {
        this.restTemplate = restTemplateBuilder.build();
        this.tracer = tracer;
    }

    @GetMapping("/a")
    public TraceResponse a() {
        log.info("Handling request in Service A");
        String traceId = tracer.currentSpan() != null ? tracer.currentSpan().context().traceId() : "N/A";
        log.info("Trace ID: {}", traceId);

        String url = serviceBUrl + "/b";
        log.info("Calling Service B at: {}", url);
        
        try {
            TraceResponse responseFromB = restTemplate.getForObject(url, TraceResponse.class);
            log.info("Received response from Service B: {}", responseFromB);
            return new TraceResponse("service-a", "Hello from A", traceId, responseFromB);
        } catch (RestClientException e) {
            log.error("Error calling Service B: {}", e.getMessage());
            return new TraceResponse("service-a", "Error calling B: " + e.getMessage(), traceId, null);
        }
    }
}
