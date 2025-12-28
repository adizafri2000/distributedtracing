package org.adi;

public record TraceResponse(String service, String message, String traceId, TraceResponse downstream) {
}
