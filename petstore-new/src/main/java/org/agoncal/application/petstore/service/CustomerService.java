package org.agoncal.application.petstore.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.NoSuchElementException;
import org.agoncal.application.petstore.aop.Loggable;
import org.agoncal.application.petstore.model.Country;
import org.agoncal.application.petstore.model.Customer;
import org.agoncal.application.petstore.repository.CountryRepository;
import org.agoncal.application.petstore.repository.CustomerRepository;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Spring port of the legacy {@code CustomerService} EJB. Credential verification is delegated to
 * Spring Security (see {@code PetstoreUserDetailsService}); the legacy
 * {@code findCustomer(login, password)} is intentionally not ported (t2 §4.4).
 */
@Service
@Transactional
@Loggable
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final CountryRepository countryRepository;
    private final PasswordEncoder passwordEncoder;

    @PersistenceContext
    private EntityManager entityManager;

    public CustomerService(CustomerRepository customerRepository,
                           CountryRepository countryRepository,
                           PasswordEncoder passwordEncoder) {
        this.customerRepository = customerRepository;
        this.countryRepository = countryRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public boolean doesLoginAlreadyExist(@NotNull String login) {
        return customerRepository.existsByLogin(login);
    }

    /**
     * Persist a new customer, hashing the raw password through the configured {@link PasswordEncoder}
     * (replacement for the removed {@code @PrePersist digestPassword}; t2 §3.2 / risk R2).
     */
    public Customer createCustomer(@NotNull Customer customer) {
        if (customer.getHomeAddress() != null
                && customer.getHomeAddress().getCountry() != null
                && customer.getHomeAddress().getCountry().getId() != null) {
            Country country = countryRepository.findById(customer.getHomeAddress().getCountry().getId())
                    .orElse(null);
            customer.getHomeAddress().setCountry(country);
        }
        if (customer.getPassword() != null) {
            customer.setPassword(passwordEncoder.encode(customer.getPassword()));
        }
        return customerRepository.save(customer);
    }

    public Customer findCustomer(@NotNull String login) {
        return customerRepository.findByLogin(login).orElse(null);
    }

    public List<Customer> findAllCustomers() { return customerRepository.findAll(); }

    public Customer updateCustomer(@NotNull Customer customer) { return customerRepository.save(customer); }

    public void removeCustomer(@NotNull Customer customer) {
        Customer attached = customerRepository.findById(customer.getId())
                .orElseThrow(() -> new NoSuchElementException("Customer not found: " + customer.getId()));
        customerRepository.delete(attached);
    }

    public Country findCountry(@NotNull Long countryId) {
        return countryRepository.findById(countryId).orElse(null);
    }

    // AbstractService-equivalent surface used by the admin controllers.
    public Customer findById(Long id) { return customerRepository.findById(id).orElse(null); }
    public Customer persist(Customer customer) { return customerRepository.save(customer); }
    public Customer merge(Customer customer) { return customerRepository.save(customer); }
    public void remove(Customer customer) { removeCustomer(customer); }
    public List<Customer> listAll() { return customerRepository.findAll(); }

    public long count(Customer example) { return customerRepository.count(buildSpecification(example)); }

    public List<Customer> page(Customer example, int page, int pageSize) {
        return customerRepository.findAll(
                buildSpecification(example),
                org.springframework.data.domain.PageRequest.of(page, pageSize)).getContent();
    }

    private Specification<Customer> buildSpecification(Customer example) {
        return (root, query, cb) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            String firstName = example.getFirstName();
            if (firstName != null && !"".equals(firstName)) {
                predicates.add(cb.like(cb.lower(root.get("firstName")), '%' + firstName.toLowerCase() + '%'));
            }
            String lastName = example.getLastName();
            if (lastName != null && !"".equals(lastName)) {
                predicates.add(cb.like(cb.lower(root.get("lastName")), '%' + lastName.toLowerCase() + '%'));
            }
            String telephone = example.getTelephone();
            if (telephone != null && !"".equals(telephone)) {
                predicates.add(cb.like(cb.lower(root.get("telephone")), '%' + telephone.toLowerCase() + '%'));
            }
            String email = example.getEmail();
            if (email != null && !"".equals(email)) {
                predicates.add(cb.like(cb.lower(root.get("email")), '%' + email.toLowerCase() + '%'));
            }
            String login = example.getLogin();
            if (login != null && !"".equals(login)) {
                predicates.add(cb.like(cb.lower(root.get("login")), '%' + login.toLowerCase() + '%'));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }
}
