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

/**
 * Entry point for the distributed trace chain.
 *
 * <p>When a client calls {@code GET /a}:
 * <ol>
 *   <li>Spring Boot (via Micrometer + OpenTelemetry bridge) automatically creates
 *       a <em>root span</em> for this incoming HTTP request.</li>
 *   <li>This controller reads the current {@code traceId} from the active span.</li>
 *   <li>It calls Service B over HTTP using {@link RestTemplate}.  Spring Boot
 *       automatically injects the {@code traceparent} header into the outgoing
 *       request, propagating the trace context to Service B.</li>
 *   <li>The nested {@link TraceResponse} that comes back from B is wrapped in A's
 *       own response, forming a chain: A → B → C.</li>
 * </ol>
 *
 * <p>Spans are exported to Jaeger via OTLP/HTTP (see {@code application.yml}).
 */
@RestController
public class AController {

    private static final Logger log = LoggerFactory.getLogger(AController.class);
    private final RestTemplate restTemplate;
    private final Tracer tracer;

    @Value("${service.b.url:http://localhost:8082}")
    private String serviceBUrl;

    public AController(RestTemplateBuilder restTemplateBuilder, Tracer tracer) {
        // RestTemplateBuilder is pre-configured by Spring Boot to include the
        // Micrometer tracing interceptor, which automatically propagates the
        // trace context (traceparent header) to downstream services.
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
