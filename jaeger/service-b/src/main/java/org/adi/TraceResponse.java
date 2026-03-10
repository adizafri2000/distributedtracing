package org.adi;

/**
 * Represents a response from a single service in the chain.
 *
 * <p>Each service wraps the downstream service's response in the {@code downstream}
 * field, building a nested structure that reflects the call chain:
 * <pre>
 *   service-a
 *     └── service-b
 *           └── service-c
 * </pre>
 *
 * <p>The {@code traceId} is captured at each hop so you can verify in the logs
 * and in the Jaeger UI that all services share the same trace ID.
 */
public record TraceResponse(String service, String message, String traceId, TraceResponse downstream) {
}
