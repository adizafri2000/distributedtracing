package org.adi;

import io.micrometer.tracing.Tracer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Mono;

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
            
            // Check if trace context is available
            if (tracer.currentSpan() != null) {
                traceId = tracer.currentSpan().context().traceId();
                log.info("Trace ID found: {}", traceId);
            } else {
                log.warn("Trace ID not found in current context");
            }
            
            TraceResponse response = new TraceResponse("service-c", "Hello from C (RPC)", traceId, null);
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
