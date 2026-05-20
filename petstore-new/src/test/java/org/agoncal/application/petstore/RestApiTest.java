package org.agoncal.application.petstore;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.greaterThan;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Smoke tests for the {@code /rest/**} JSON API. Per t2 §7 the REST chain is
 * {@code permitAll}, so unauthenticated requests must succeed.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RestApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listCategoriesReturnsJsonArray() throws Exception {
        mockMvc.perform(get("/rest/categories").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()", greaterThan(0)))
                .andExpect(jsonPath("$[0].name").exists());
    }

    @Test
    void findCategoryByIdReturnsSeededCategory() throws Exception {
        mockMvc.perform(get("/rest/categories/1000").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Fish"));
    }

    @Test
    void findUnknownCategoryReturns404() throws Exception {
        mockMvc.perform(get("/rest/categories/999999").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }
}
