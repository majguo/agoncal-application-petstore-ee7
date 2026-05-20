package org.agoncal.application.petstore;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot 3 entry point for the Petstore rewrite (replaces JAX-RS {@code RestApplication}
 * and Java EE bootstrap). Component scan begins at this package.
 */
@SpringBootApplication
public class PetstoreApplication {

    public static void main(String[] args) {
        SpringApplication.run(PetstoreApplication.class, args);
    }
}
