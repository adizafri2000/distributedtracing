package org.adi;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import io.micrometer.tracing.Tracer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.rsocket.RSocketRequester;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Middle service in the distributed trace chain.
 *
 * <p>When a client calls {@code GET /b}:
 * <ol>
 *   <li>Spring Boot creates a child span linked to the trace started by Service A.
 *       The {@code traceparent} header propagated by Service A's RestTemplate is
 *       automatically parsed and used to set the parent span.</li>
 *   <li>This controller wraps the outgoing RSocket call inside a Micrometer
 *       {@link Observation} so that the trace context is preserved across the
 *       reactive boundary.</li>
 *   <li>Service C is called via RSocket TCP on the route {@code c-rpc}.</li>
 * </ol>
 *
 * <p>Why wrap in an Observation?
 * RSocket uses Project Reactor under the hood and switches threads internally.
 * Wrapping the call in {@code Observation.createNotStarted(...).observe(...)}
 * ensures that the active span is stored in the Reactor Context so it can be
 * picked up on any subscriber thread.  {@code Hooks.enableAutomaticContextPropagation()}
 * in {@link ServiceBApplication} completes the picture.
 */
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

        // Wrap the RSocket call in an Observation to propagate the trace context
        // across the reactive/thread boundary inside the RSocket client.
        return Observation.createNotStarted("rsocket.client.call", observationRegistry)
                .observe(() -> {
                    try {
                        TraceResponse responseFromC = rSocketRequester
                                .route("c-rpc")
                                .retrieveMono(TraceResponse.class)
                                .doOnError(e -> log.error("Error calling Service C: {}", e.getMessage()))
                                .block(); // blocking here keeps the demo simple and easy to follow

                        log.info("Received response from Service C: {}", responseFromC);
                        return new TraceResponse("service-b", "Hello from B", traceId, responseFromC);
                    } catch (Exception e) {
                        log.error("Failed to get response from Service C", e);
                        return new TraceResponse("service-b", "Error calling C: " + e.getMessage(), traceId, null);
                    }
                });
    }
}
