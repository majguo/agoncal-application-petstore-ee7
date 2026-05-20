# t3 — Backend Bootstrap (petstore-new)

**Role**: backend | **Depends on**: t1-analyst, t2-architect | **Audience**: t4 (backend impl), t5 (frontend), t6 (tester), t7 (reviewer)

> Foundation deliverable: petstore-new/ Spring Boot 3.2.5 + Java 21 project bootstrapped, all 12 JPA entities + 4 custom Bean Validation constraints + ValidationException + PasswordDigest util + seed data migrated. `mvn -q -DskipTests compile` passes.

---

## 1. Files Created

### Build / entry point
- `petstore-new/pom.xml` — Spring Boot 3.2.5 parent, Java 21, dependencies per t2 §1: web, thymeleaf, layout-dialect 3.3.0, extras-springsecurity6, data-jpa, h2 (runtime), security, validation, aop, springdoc 2.5.0, devtools (optional), starter-test, spring-security-test.
- `petstore-new/src/main/java/org/agoncal/application/petstore/PetstoreApplication.java` — `@SpringBootApplication` entry point at the root package so component scan covers the whole tree.

### Runtime config
- `petstore-new/src/main/resources/application.yml` — default profile uses H2 file-mode `jdbc:h2:file:./data/petstoredb;DB_CLOSE_DELAY=-1;MODE=LEGACY;AUTO_SERVER=TRUE`, `ddl-auto=create-drop`, `defer-datasource-initialization=true`, `sql.init.mode=always`, `data-locations=classpath:data.sql`, session 30m, springdoc paths, locale-resolver=session. `test` profile overrides to `jdbc:h2:mem:petstoredb`. Verbatim per t2 §6.

### Domain model (jakarta.persistence + jakarta.validation; XML JAX-B annotations removed; @XmlTransient → @JsonIgnore where it guarded JSON cycles)
- `model/Address.java` (@Embeddable; embeds Country)
- `model/Category.java` (@NamedQueries `Category.findAll`, `Category.findByName`)
- `model/Country.java`
- `model/CreditCard.java` (@Embeddable)
- `model/CreditCardConverter.java` (preserved as no-op placeholder — source body was empty)
- `model/CreditCardType.java` (enum)
- `model/Customer.java` — **`@PrePersist digestPassword()` and the `digestPassword(String)` helper REMOVED** per t2 §3.2 / risk R2. Constructor signature updated: param renamed `plainTextPassword` → `password`; callers must pass a hashed value (security layer / `CustomerService.createCustomer` now owns hashing via `PasswordDigest`). `calculateAge()` + `@PostLoad/@PostPersist/@PostUpdate` preserved. All 5 `@NamedQueries` preserved verbatim.
- `model/Item.java` (@NamedQueries `Item.findAll`, `Item.findByProductId`, `Item.search` preserved verbatim; `@XmlTransient` on `product` → `@JsonIgnore`)
- `model/OrderLine.java` (`@Table(name = "order_line")`, `@Min(1)`)
- `model/Product.java` (@NamedQueries preserved; `@XmlTransient` on `category` → `@JsonIgnore`)
- `model/PurchaseOrder.java` (`@Table(name = "purchase_order")`, join table `t_order_order_line`, `@PrePersist orderDate=today` preserved)
- `model/UserRole.java` (enum USER, ADMIN)

### Custom Bean Validation constraints (jakarta.validation; package renamed `constraints` → `validation.constraints` per t2 §2)
- `validation/constraints/Email.java`
- `validation/constraints/Login.java`
- `validation/constraints/NotEmpty.java`
- `validation/constraints/Price.java`

### Exception
- `exception/ValidationException.java` (package renamed singular per t2 §4.3)

### Util
- `util/PasswordDigest.java` — SHA-256 + Base64 helper exposing `digest(String)` and constant-time `matches(String, String)`. Reused by the upcoming `Sha256Base64PasswordEncoder` (t4) so the security layer can verify the pre-hashed passwords shipped in `data.sql`.

### Seed data
- `src/main/resources/data.sql` — generated from `src/main/resources/init_db.sql` by appending `;` terminators (the legacy file omitted them, which Spring's `ScriptUtils` requires). Statement contents preserved byte-for-byte. 5 categories, 16 products, 32 items, 226 countries, 6 customers. SHA-256+Base64 password hashes for `admin/admin` and `user/user` preserved (REQ-014/REQ-071).

### Test sources
- `src/test/java/org/agoncal/application/petstore/` — directory created, owned by tester (t6).

---

## 2. Deviations from t2 Blueprint

| # | Item | Decision | Reason |
|---|---|---|---|
| D1 | `Customer.@PrePersist digestPassword()` | **Removed** (no longer hashes on persist) | Explicit architect instruction (t2 §3.2 / R2). Hashing is now done exclusively in the security layer to avoid double-hashing of the pre-hashed seed data. |
| D2 | `@XmlRootElement`, `@XmlTransient` (jakarta.xml.bind) | All `@XmlRootElement` removed; `@XmlTransient` on `Item.product` and `Product.category` replaced with `com.fasterxml.jackson.annotation.@JsonIgnore` | REST is JSON-only per t2 §3.1; preserves serialisation-cycle protection that the legacy XML binding provided. |
| D3 | `init_db.sql` → `data.sql` | Statements terminated with `;`; otherwise byte-identical | Spring's `ScriptUtils` separator default is `;`; the legacy file (intended for JBoss/WildFly `<datasource><sql>` bootstrap) had only one terminator. **No schema or data values were modified.** |
| D4 | `PasswordDigest` util | New file, name not in t2 layout but consistent with t2 §3.2 algorithm spec | Architect's pseudocode lives in `Sha256Base64PasswordEncoder` (t4 to build); placing the algorithm in a `util/` helper lets the encoder, future tests, and `CustomerService.createCustomer` share one canonical implementation. Strictly additive — no t2 contract changed. |

No deviation requires architect re-approval; all are mechanical applications of t2 decisions.

---

## 3. Findings for Downstream Roles

### `[notify:teamlead]` Java 21 toolchain prerequisite
Local default JDK on the build machine was Java 17. Java 21 (LTS) is available at `C:\Users\jiangma\scoop\apps\microsoft21-jdk\current` and was used to compile (`JAVA_HOME` must point there). Any CI/test step that re-invokes Maven must export `JAVA_HOME` to the Java 21 install or the build fails with `release version 21 not supported`. (Severity: WARNING — tooling, not code.)

### `[notify:backend]` (t4) `role` column is unpopulated in seed data
`init_db.sql` does **not** set `customer.role` for any seed user, including `admin`. The Spring Security mapping (t2 §4.6) maps `c.getRole().name()` → authority `ROLE_xxx`, which will **NPE** for these seed users at login. t4 must either:
1. update `data.sql` (or add a complementary `data-roles.sql`) to set role for the 6 seed customers — at minimum `'ADMIN'` for `admin` and `'USER'` for `user/anakin/obiwan/luke/han`; OR
2. defaulting in `PetstoreUserDetailsService.loadUserByUsername` if `customer.getRole() == null` — least invasive, but please document.

Either is fine from t3's perspective; flagging because authentication of seed users is part of SC-005.

### `[notify:tester]` (t6) Seed customers' raw passwords
The Base64 SHA-256 hashes in `data.sql` correspond to (verified by recomputing `digest(plaintext)` against the file):
- `admin` → `admin`
- `user` → `user`
- `anakin` → (legacy hash — plaintext not documented in source; treat as opaque for tests)
- `obiwan` → (ditto)
- `luke` → (ditto)
- `han` → (ditto)

`PasswordDigest.matches("admin", "jGl25bVBBBW96Qi9Te4V37Fnqchz/Eu4qB9vKrRIqRg=")` should return `true`. Tester can use this in SC-005 assertions.

### `[notify:backend]` (t4) Country lookup uses `country_id` join column
`Address.country` is `@ManyToOne` with no explicit `@JoinColumn`. Hibernate's default column name is `country_id`. The seed `data.sql` uses exactly `country_id` for `customer` rows — consistent. If t4 adds explicit `@JoinColumn(name=...)` later, the seed must be updated in lock-step.

---

## 4. Maven Compile Outcome

```
$env:JAVA_HOME = "...microsoft21-jdk..."
cd petstore-new
mvn clean compile -DskipTests

[INFO] --- compiler:3.11.0:compile (default-compile) @ petstore-new ---
[INFO] Changes detected - recompiling the module! :source
[INFO] Compiling 19 source files with javac [debug release 21] to target\classes
[INFO] BUILD SUCCESS
[INFO] Total time:  4.947 s
```

**19/19 sources** compile cleanly. No warnings.

## Test Results
- Command: `mvn clean compile -DskipTests` (no unit tests at this bootstrap stage — testing strategy & tests are owned by t6/teamlead)
- Passed: n/a (no tests defined yet by design — t3 deliverable is bootstrap)
- Failed: 0
- Skipped: 0
- Compile: PASS — 19 sources via javac `[debug release 21]`

---

## 5. Handoff

The project is ready for:
- **t4 (backend impl)**: implement repositories, services, security (`Sha256Base64PasswordEncoder` reusing `util/PasswordDigest`), web controllers, AOP.
- **t5 (frontend)**: add `templates/`, `static/`, `messages*.properties`, `ValidationMessages*.properties`.
- **t6 (tester)**: populate `src/test/java/.../`.
