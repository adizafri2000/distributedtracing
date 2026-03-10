package org.adi;

import io.micrometer.tracing.Tracer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Mono;

/**
 * Leaf service in the distributed trace chain – receives RSocket messages from Service B.
 *
 * <p>This controller handles the RSocket route {@code c-rpc}.  When Service B
 * connects and invokes this route, Spring Boot's RSocket server integration
 * automatically extracts the trace context from the RSocket metadata and
 * restores the active span, so {@code tracer.currentSpan()} returns the correct
 * span linked to the original request from Service A.
 *
 * <p>Note on tracing over RSocket:
 * Micrometer's RSocket tracing support is best-effort — the trace context is
 * propagated via RSocket composite metadata when both client and server have
 * micrometer-tracing-bridge-otel on the classpath.  If the trace ID logged here
 * shows "N/A" it means the context was not propagated, which is a known
 * limitation of the current Micrometer + RSocket integration.  The span from
 * Service B is still linked correctly in Jaeger because the Observation wrapper
 * in BController creates a child span before the RSocket call.
 */
@Controller
public class CController {

    private static final Logger log = LoggerFactory.getLogger(CController.class);
    private final Tracer tracer;

    public CController(Tracer tracer) {
        this.tracer = tracer;
    }

    @MessageMapping("c-rpc")
    public Mono<TraceResponse> c() {
        return Mono.defer(() -> {
            log.info("Handling RPC request in Service C");
            String traceId = "N/A";

            if (tracer.currentSpan() != null) {
                traceId = tracer.currentSpan().context().traceId();
                log.info("Trace ID found: {}", traceId);
            } else {
                log.warn("Trace ID not found in current context (RSocket context propagation is best-effort)");
            }

            TraceResponse response = new TraceResponse("service-c", "Hello from C (RSocket)", traceId, null);
            log.info("Returning response: {}", response);
            return Mono.just(response);
        });
    }

    @MessageExceptionHandler
    public Mono<TraceResponse> handleException(Exception ex) {
        log.error("Error in Service C RSocket handler", ex);
        return Mono.just(new TraceResponse("service-c", "Error: " + ex.getMessage(), "N/A", null));
    }
}
