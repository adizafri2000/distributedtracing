package org.adi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import reactor.core.publisher.Hooks;

@SpringBootApplication
public class ServiceBApplication {
    public static void main(String[] args) {
        // Reactor's automatic context propagation must be enabled explicitly so
        // that the Micrometer/OpenTelemetry trace context flows across reactive
        // operator boundaries.  Without this, the traceId would be lost when the
        // RSocket client internally switches threads via a Reactor scheduler.
        Hooks.enableAutomaticContextPropagation();
        SpringApplication.run(ServiceBApplication.class, args);
    }
}
