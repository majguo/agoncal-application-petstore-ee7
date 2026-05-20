package org.agoncal.application.petstore.security;

import org.agoncal.application.petstore.util.PasswordDigest;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Spring Security {@link PasswordEncoder} that wraps {@link PasswordDigest}'s SHA-256+Base64
 * algorithm so the pre-hashed passwords shipped in {@code data.sql} remain valid (REQ-014/071,
 * t2 §3.2). Implements the {@code matches} side of REQ-076 (real password verification).
 */
public class Sha256Base64PasswordEncoder implements PasswordEncoder {

    @Override
    public String encode(CharSequence rawPassword) {
        if (rawPassword == null) {
            throw new IllegalArgumentException("rawPassword must not be null");
        }
        return PasswordDigest.digest(rawPassword.toString());
    }

    @Override
    public boolean matches(CharSequence rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null) {
            return false;
        }
        return PasswordDigest.matches(rawPassword.toString(), encodedPassword);
    }
}
