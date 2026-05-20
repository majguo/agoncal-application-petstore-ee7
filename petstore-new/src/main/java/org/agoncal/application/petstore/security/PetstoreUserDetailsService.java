package org.agoncal.application.petstore.security;

import java.util.Collections;
import org.agoncal.application.petstore.model.Customer;
import org.agoncal.application.petstore.model.UserRole;
import org.agoncal.application.petstore.repository.CustomerRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Loads a {@link Customer} by login and maps it to Spring Security's {@link UserDetails}.
 * Replaces the JAAS chain ({@code LoginContextProducer}/{@code SimpleLoginModule}, t2 §4.6).
 *
 * <p>Role mapping (data.sql ships {@code role} column as NULL per t3 inbox guidance):
 * non-null {@link UserRole} → {@code ROLE_<name>}; else login {@code "admin"} → {@code ROLE_ADMIN};
 * otherwise {@code ROLE_USER}. Keeps the seed file byte-identical while gating
 * {@code /admin/**} per REQ-080.
 */
@Service
@Transactional(readOnly = true)
public class PetstoreUserDetailsService implements UserDetailsService {

    private final CustomerRepository customerRepository;

    public PetstoreUserDetailsService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Customer customer = customerRepository.findByLogin(username)
                .orElseThrow(() -> new UsernameNotFoundException("Unknown user: " + username));

        UserRole role = customer.getRole();
        String authority;
        if (role != null) {
            authority = "ROLE_" + role.name();
        } else if ("admin".equals(customer.getLogin())) {
            authority = "ROLE_ADMIN";
        } else {
            authority = "ROLE_USER";
        }

        return User.withUsername(customer.getLogin())
                .password(customer.getPassword())
                .authorities(Collections.singletonList(new SimpleGrantedAuthority(authority)))
                .accountExpired(false)
                .accountLocked(false)
                .credentialsExpired(false)
                .disabled(false)
                .build();
    }
}
