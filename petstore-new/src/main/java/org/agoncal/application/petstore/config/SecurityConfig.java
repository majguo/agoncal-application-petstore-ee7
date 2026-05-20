package org.agoncal.application.petstore.config;

import org.agoncal.application.petstore.security.Sha256Base64PasswordEncoder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Spring Security configuration per t2 §7. Two filter chains:
 * <ol>
 *   <li>{@code restChain} @Order(1), securityMatcher {@code /rest/**}: stateless HTTP Basic,
 *       CSRF disabled, all permitted (REST in the source was unauthenticated).</li>
 *   <li>{@code webChain} @Order(2): form login at {@code /login}, logout at {@code /logout},
 *       {@code /admin/**} requires {@code ROLE_ADMIN} (REQ-080), shopping/static paths permitted,
 *       cart and account paths authenticated.</li>
 * </ol>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new Sha256Base64PasswordEncoder();
    }

    @Bean
    @Order(1)
    public SecurityFilterChain restSecurityFilterChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher("/rest/**")
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(Customizer.withDefaults())
                .authorizeHttpRequests(a -> a.anyRequest().permitAll());
        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain webSecurityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(a -> a
                        .requestMatchers(
                                "/",
                                "/shopping/**",
                                "/signon", "/signup", "/login",
                                "/createaccount",
                                "/locale/**",
                                "/css/**", "/icons/**", "/images/**", "/webjars/**",
                                "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html",
                                "/h2-console/**",
                                "/error/**"
                        ).permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/cart/**", "/confirmorder/**", "/orderconfirmed/**",
                                "/showaccount", "/updateaccount").authenticated()
                        .anyRequest().authenticated())
                .formLogin(f -> f
                        .loginPage("/signon")
                        .loginProcessingUrl("/login")
                        .usernameParameter("username")
                        .passwordParameter("password")
                        .defaultSuccessUrl("/shopping/main", true)
                        .failureUrl("/signon?error")
                        .permitAll())
                .logout(l -> l
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/signon?logout")
                        .permitAll())
                .csrf(Customizer.withDefaults())
                .exceptionHandling(eh -> eh.accessDeniedPage("/error/403"));
        return http.build();
    }
}
