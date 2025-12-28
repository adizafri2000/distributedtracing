package org.adi;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import io.micrometer.tracing.Tracer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.rsocket.RSocketRequester;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BController {

    private static final Logger log = LoggerFactory.getLogger(BController.class);
    private final Tracer tracer;
    private final RSocketRequester rSocketRequester;
    private final ObservationRegistry observationRegistry;

    public BController(Tracer tracer, RSocketRequester rSocketRequester, ObservationRegistry observationRegistry) {
        this.tracer = tracer;
        this.rSocketRequester = rSocketRequester;
        this.observationRegistry = observationRegistry;
    }

    @GetMapping("/b")
    public TraceResponse b() {
        log.info("Handling request in Service B");
        String traceId = tracer.currentSpan() != null ? tracer.currentSpan().context().traceId() : "N/A";
        log.info("Trace ID: {}", traceId);
        
        log.info("Calling Service C via RSocket (route: c-rpc)");
        
        // Create a new observation for the RSocket call to ensure context is propagated
        return Observation.createNotStarted("rsocket.client.call", observationRegistry)
                .observe(() -> {
                    try {
                        // Call Service C via RSocket (RPC) and expect a TraceResponse object
                        TraceResponse responseFromC = rSocketRequester
                                .route("c-rpc")
                                .retrieveMono(TraceResponse.class)
                                .doOnError(e -> log.error("Error calling Service C: {}", e.getMessage()))
                                .block(); // Blocking for simplicity in this demo

                        log.info("Received response from Service C: {}", responseFromC);
                        return new TraceResponse("service-b", "Hello from B", traceId, responseFromC);
                    } catch (Exception e) {
                        log.error("Failed to get response from Service C", e);
                        return new TraceResponse("service-b", "Error calling C: " + e.getMessage(), traceId, null);
                    }
                });
    }
}
