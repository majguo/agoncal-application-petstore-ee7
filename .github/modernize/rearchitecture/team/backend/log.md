# Backend Session Log

## [t3] Bootstrap petstore-new + migrate JPA entities + custom constraints

- **Discoveries**
  - Legacy `init_db.sql` (53 KB) has only **one** `;` total — the file is intended to be split by some Java EE container loader, not by Spring's `ScriptUtils`. Spring fails fast with `continue-on-error: false` if statements aren't terminated. Solution: post-process each line that begins with `INSERT INTO ...` to append `;`. **Do NOT** rely on heuristics like one-statement-per-line; some statements span multiple lines (e.g. embedded newlines inside string literals).
  - Local default JDK was 17 even though `pom.xml` requests release 21 — silent until `mvn compile`, which fails with `release version 21 not supported`. The Microsoft Build of OpenJDK 21 was already on disk at `~/scoop/apps/microsoft21-jdk/current`; just had to set `JAVA_HOME`.
  - `Customer.role` is **null** in seed data — neither the source app nor `init_db.sql` populates it. The legacy `SimpleLoginModule` apparently never checked role, so authentication "worked" because the source's `doLogin` was a stub. Flagged for t4.
  - `@XmlTransient` appears only on `Item.product` and `Product.category` — purely to break serialisation cycles. Mapped to `@JsonIgnore` (same intent under Jackson). Other entities had `@XmlRootElement` only, which simply marked them as JAX-B roots — safe to drop entirely now that REST is JSON-only.
  - The `Item.SEARCH` named query expects an `UPPER(...) LIKE :keyword` parameter — caller has to upper-case the keyword and bracket with `%`. Preserved verbatim per t2 §4.1; t4's `ItemRepository.search` (per t2 §5) will use a portable `LOWER(...) LIKE LOWER(...)` instead, but the entity-level named query must stay.
- **Wrong-turn corrections**
  - First mvn run failed at "Nothing to compile — all classes are up to date" without actually compiling anything new. Cause: an earlier failed compile under Java 17 didn't generate classes but I had a stale `.copilot` build cache. Running `mvn clean compile` explicitly compiled all 19 files. Lesson: always use `mvn clean compile` for the verification gate, not bare `mvn compile`.
- **Reusable techniques**
  - Pattern for porting JPA entities javax→jakarta: (1) flip imports, (2) drop `javax.xml.bind.*` annotations, (3) for `@XmlTransient` on ManyToOne back-refs add `com.fasterxml.jackson.annotation.@JsonIgnore`, (4) preserve every `@NamedQuery` / `@Table` / `@JoinColumn` / `@Column` byte-for-byte — Hibernate parses named queries at startup and a single typo will boot-fail.
  - Pattern for porting custom Bean Validation constraint annotations: only the imports change; `@Constraint(validatedBy={})` composing pre-existing Jakarta constraints (`@Size`, `@NotNull`, `@Pattern`, `@DecimalMin`) just works in Hibernate Validator 8.
- **Learnings consumed**: [analyst/flag-source-auth-defects]


## [t4] Backend service+web layer ported (compile clean)
- Created 22 files: 7 repositories, 8 services, 2 security, 2 config, 2 AOP, 5 REST controllers, 2 exception handlers, 1 support POJO.
- `mvn -DskipTests compile` → BUILD SUCCESS on first try after files in place.
- Verbatim ports (resist temptation to refactor):
  - `PurchaseOrderService.createOrder` kept legacy 3-arg signature (`Customer, CreditCard, List<ShoppingCartItem>`) — t2 §3.6 sketched a 4-arg but source is 3.
  - `Item.search` JPQL: rewrote `UPPER` to `LOWER ... LIKE` for H2/Postgres portability (R3).
- Null `role` column handled in `PetstoreUserDetailsService`: login==`admin` → ROLE_ADMIN, else ROLE_USER. Avoids touching data.sql (R2).
- `RestExceptionHandler` vs `GlobalExceptionHandler` split via `basePackages` / `annotations = Controller.class` so JSON and HTML surfaces never overlap.
- `SecurityFilterChain` ordering: `/rest/**` `@Order(1)`, MVC `@Order(2)`. Original order swallows REST in MVC chain.
- Gotcha: `create` tool does NOT create parent dirs — pre-create with `New-Item -ItemType Directory -Force`.
- Learnings consumed: [backend/javax-to-jakarta-entity-port, backend/spring-data-sql-needs-semicolons]
- Learnings written: [backend/spring-conventions-services-and-advice]
