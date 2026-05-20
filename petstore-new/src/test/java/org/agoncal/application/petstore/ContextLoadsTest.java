package org.agoncal.application.petstore;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Smoke test verifying that the Spring context starts cleanly.
 * Uses the `test` profile to bind an in-memory H2 datasource.
 */
@SpringBootTest
@ActiveProfiles("test")
class ContextLoadsTest {

    @Test
    void contextLoads() {
        // If the context fails to load, this test fails.
    }
}
