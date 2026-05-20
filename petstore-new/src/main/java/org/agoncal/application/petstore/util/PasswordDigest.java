package org.agoncal.application.petstore.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/**
 * SHA-256 + Base64 password hashing helper.
 *
 * <p>Mirrors the legacy {@code Customer.digestPassword(String)} algorithm from the Java EE source
 * so that pre-hashed passwords shipped in {@code data.sql} continue to authenticate after the
 * Spring Boot 3 rewrite. Per architect decision t2 §3.2, hashing is performed exclusively in the
 * security layer (this helper + the Spring Security {@code PasswordEncoder}) — entity lifecycle
 * callbacks no longer hash.
 *
 * <p>Algorithm:
 * <pre>
 *     Base64.encode( SHA-256( password.getBytes(UTF-8) ) )
 * </pre>
 *
 * <p>NOTE: SHA-256 without a per-user salt is weak against rainbow tables. This is preserved
 * intentionally to keep the seed data working; upgrading to BCrypt is a follow-up task outside
 * this run (architect risk R2; see t2-architect.md §3.2).
 */
public final class PasswordDigest {

    private PasswordDigest() {
        // utility
    }

    /**
     * Hash {@code plainText} using SHA-256 and return its Base64 encoding.
     *
     * @param plainText raw password; must not be {@code null}
     * @return Base64-encoded SHA-256 digest
     */
    public static String digest(String plainText) {
        if (plainText == null) {
            throw new IllegalArgumentException("plainText must not be null");
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(plainText.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is required by every JRE; cannot happen.
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    /**
     * Constant-time comparison of a raw password's digest against a stored Base64 digest.
     *
     * @param plainText  raw password supplied by the user
     * @param storedHash Base64-encoded SHA-256 digest from persistent storage
     * @return {@code true} iff the computed digest equals the stored hash
     */
    public static boolean matches(String plainText, String storedHash) {
        if (plainText == null || storedHash == null) {
            return false;
        }
        String computed = digest(plainText);
        return MessageDigest.isEqual(
                computed.getBytes(StandardCharsets.UTF_8),
                storedHash.getBytes(StandardCharsets.UTF_8));
    }
}
