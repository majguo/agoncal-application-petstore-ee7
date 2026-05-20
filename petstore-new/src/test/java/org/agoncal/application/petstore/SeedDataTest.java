package org.agoncal.application.petstore;

import org.agoncal.application.petstore.repository.CategoryRepository;
import org.agoncal.application.petstore.repository.CountryRepository;
import org.agoncal.application.petstore.repository.CustomerRepository;
import org.agoncal.application.petstore.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies that classpath:data.sql seeded the in-memory H2 database with the
 * expected reference data per t3-backend.md §"Seed data".
 */
@SpringBootTest
@ActiveProfiles("test")
class SeedDataTest {

    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private CountryRepository countryRepository;

    @Test
    void productsAreSeeded() {
        assertThat(productRepository.count()).isGreaterThanOrEqualTo(1);
    }

    @Test
    void categoriesAreSeeded() {
        assertThat(categoryRepository.count()).isGreaterThanOrEqualTo(1);
    }

    @Test
    void sixCustomersAreSeededIncludingAdmin() {
        assertThat(customerRepository.count()).isEqualTo(6);
        assertThat(customerRepository.findByLogin("admin")).isPresent();
        assertThat(customerRepository.findByLogin("user")).isPresent();
    }

    @Test
    void countriesAreSeeded() {
        // Sanity check — countries reference is required for customer addresses.
        assertThat(countryRepository.count()).isGreaterThan(0);
    }
}
