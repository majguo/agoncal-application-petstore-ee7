package org.agoncal.application.petstore;

import org.agoncal.application.petstore.util.PasswordDigest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Validates the security primitives wired during the JAAS → Spring Security port:
 *
 * <ul>
 *   <li>{@link PasswordDigest#matches(String, String)} reproduces the legacy
 *       SHA-256+Base64 algorithm and accepts the seeded admin hash.</li>
 *   <li>{@link UserDetailsService} loads the seeded {@code admin} customer
 *       and exposes the {@code ROLE_ADMIN} authority (REQ-080).</li>
 *   <li>The {@link PasswordEncoder} bean is the same SHA-256+Base64
 *       implementation so login succeeds against the data.sql hashes.</li>
 * </ul>
 */
@SpringBootTest
@ActiveProfiles("test")
class SecurityTest {

    /** Same hash shipped in data.sql for the {@code admin} customer. */
    private static final String ADMIN_HASH = "jGl25bVBBBW96Qi9Te4V37Fnqchz/Eu4qB9vKrRIqRg=";

    @Autowired
    private UserDetailsService userDetailsService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void passwordDigestMatchesSeededAdminHash() {
        assertThat(PasswordDigest.matches("admin", ADMIN_HASH)).isTrue();
        assertThat(PasswordDigest.matches("wrong", ADMIN_HASH)).isFalse();
    }

    @Test
    void passwordEncoderMatchesSeededAdminHash() {
        assertThat(passwordEncoder.matches("admin", ADMIN_HASH)).isTrue();
        assertThat(passwordEncoder.matches("wrong", ADMIN_HASH)).isFalse();
    }

    @Test
    void userDetailsServiceLoadsAdminWithAdminRole() {
        UserDetails admin = userDetailsService.loadUserByUsername("admin");
        assertThat(admin.getUsername()).isEqualTo("admin");
        assertThat(admin.getPassword()).isEqualTo(ADMIN_HASH);
        assertThat(admin.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .contains("ROLE_ADMIN");
    }

    @Test
    void userDetailsServiceLoadsRegularUserWithoutAdminRole() {
        UserDetails user = userDetailsService.loadUserByUsername("user");
        assertThat(user.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .doesNotContain("ROLE_ADMIN");
    }
}
