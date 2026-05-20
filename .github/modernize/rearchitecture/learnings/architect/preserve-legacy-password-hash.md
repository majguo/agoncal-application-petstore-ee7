# Preserve Legacy Password Hash on Brownfield Rewrite

When migrating an app whose seed SQL contains pre-hashed user passwords, preserve the source's hashing algorithm rather than upgrading — or you must also regenerate the seed.

## What Happened
On `agoncal-application-petstore-ee7` → Spring Boot 3 rewrite (t2-architect), the source `Customer.@PrePersist` hashed passwords with `Base64(SHA-256(plain))` and shipped `init_db.sql` containing the resulting hashes for the demo accounts `user/user` and `admin/admin`. Spring Security's natural choice is BCrypt, but switching the algorithm at the rewrite would invalidate every hash in the seed SQL — both demo accounts would fail to authenticate (REQ-014/SC-005). The chosen path is a custom `Sha256Base64PasswordEncoder` implementing Spring's `PasswordEncoder` and removing the entity's `@PrePersist` body (hashing moves to the service layer to avoid double-hashing).

## Takeaway
- Before picking a `PasswordEncoder` for a brownfield rewrite, grep the seed/data SQL for `password`/`pwd` columns and check what algorithm produced them.
- If the source hashes inside an entity callback (`@PrePersist`), **remove that callback body** before persisting through Spring; let `PasswordEncoder.encode()` be the single hashing site.
- If you do upgrade the algorithm (e.g. BCrypt), you OWN regenerating every seed hash — call it out explicitly in the design doc and update tests.

## Example
```java
public class Sha256Base64PasswordEncoder implements PasswordEncoder {
  @Override public String encode(CharSequence raw) {
    var md = MessageDigest.getInstance("SHA-256");
    return Base64.getEncoder().encodeToString(md.digest(raw.toString().getBytes(UTF_8)));
  }
  @Override public boolean matches(CharSequence raw, String hash) {
    return MessageDigest.isEqual(encode(raw).getBytes(), hash.getBytes());
  }
}
```

## History
- 2026-05-20 (petstore-rearchitecture/t2): initial
