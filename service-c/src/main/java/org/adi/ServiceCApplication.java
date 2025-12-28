package org.adi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import reactor.core.publisher.Hooks;

@SpringBootApplication
public class ServiceCApplication {
    public static void main(String[] args) {
        // Enable automatic context propagation for Reactor
        Hooks.enableAutomaticContextPropagation();
        SpringApplication.run(ServiceCApplication.class, args);
    }
}
