package org.adi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import reactor.core.publisher.Hooks;

@SpringBootApplication
public class ServiceCApplication {
    public static void main(String[] args) {
        // Reactor's automatic context propagation must be enabled explicitly so
        // that the Micrometer/OpenTelemetry trace context is available inside
        // reactive operators (e.g. Mono.defer) used in CController.
        Hooks.enableAutomaticContextPropagation();
        SpringApplication.run(ServiceCApplication.class, args);
    }
}
