package org.adi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import reactor.core.publisher.Hooks;

@SpringBootApplication
public class ServiceBApplication {
    public static void main(String[] args) {
        // Enable automatic context propagation for Reactor (needed for RSocket client tracing)
        Hooks.enableAutomaticContextPropagation();
        SpringApplication.run(ServiceBApplication.class, args);
    }
}
