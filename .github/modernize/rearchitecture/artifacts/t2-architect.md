# t2 — Target Architecture: Spring Boot 3 + Thymeleaf (petstore-new)

**Role**: architect | **Depends on**: t1-analyst | **Audience**: t3 (backend bootstrap), t4 (backend impl), t5 (frontend), t6 (tester), t7 (reviewer)

> Blueprint for migrating Java EE 7 Petstore → Spring Boot 3. **HOW** to implement REQ-001…REQ-123 in t1-analyst.md. Implementation roles MUST follow this document; deviations require `[notify:architect]`.

---

## 1. Stack & Versions

| Concern | Choice | Rationale |
|---|---|---|
| JDK | **Java 21 (LTS)** | Current LTS at time of rewrite; Spring Boot 3.2+ baseline is 17, 21 chosen for forward stability. Maven `<maven.compiler.release>21</maven.compiler.release>`. |
| Build | **Maven** with `spring-boot-starter-parent:3.2.5` | Petstore source is Maven; match for least friction. Use `spring-boot-maven-plugin` for repackage / `spring-boot:run`. |
| Servlet container | Embedded **Tomcat** (default) | REQ-120 (single JAR). |
| Persistence | **Spring Data JPA + Hibernate 6.x** (Jakarta `jakarta.persistence.*`) | REQ-100/101. Hibernate ships with Spring Boot 3; preserves entity model 1:1 after `javax→jakarta` rename. |
| DB | **H2 file-mode** (`jdbc:h2:file:./data/petstoredb;DB_CLOSE_DELAY=-1;MODE=LEGACY`) default; H2 in-mem profile (`test`) | REQ-101: drop-and-create + load `init_db.sql` on each startup. No PostgreSQL — adds infra for zero value here. H2 `MODE=LEGACY` accepts the source's MySQL/Derby-flavored `init_db.sql` without rewrites. |
| View | **Thymeleaf 3.1** + `thymeleaf-layout-dialect` | Layout dialect chosen over pure fragments — source uses `<ui:composition template="…">` (template inheritance) which maps 1:1 to `layout:decorate` / `layout:fragment`. Cleaner port than ad-hoc `th:replace` fragments. |
| Security | **Spring Security 6** (form login + role-based authz) | REQ-070..080. Replaces JAAS `SimpleLoginModule`. |
| Validation | **Hibernate Validator 8** (Jakarta Validation 3) | Custom constraints `@Login`, `@Email`, `@NotEmpty`, `@Price` preserved verbatim (package renames only). |
| Logging | **SLF4J + Logback** (Spring Boot default) | Replaces `LoggingProducer` (`java.util.logging`). |
| AOP | **spring-boot-starter-aop** (AspectJ-style) | REQ-110: replaces `@Loggable` CDI interceptor. |
| API docs | **springdoc-openapi 2.x** (`springdoc-openapi-starter-webmvc-ui`) | REQ-068: serves `/v3/api-docs` and Swagger UI at `/swagger-ui.html`. Replaces hand-maintained `swagger.json`. |
| i18n | Spring `ResourceBundleMessageSource` + `SessionLocaleResolver` + `LocaleChangeInterceptor` | REQ-112. Bundles keep names `Messages` / `ValidationMessages`. |
| Test | spring-boot-starter-test (JUnit 5, MockMvc, AssertJ); optional `spring-security-test` | tester (t6) selects integration test approach. |

### Maven coordinates (target)

```
groupId:    org.agoncal.application.petstore   (preserved per task brief)
artifactId: petstore-new
version:    1.0.0-SNAPSHOT
packaging:  jar
```

### pom.xml dependency set (authoritative)

Parent: `org.springframework.boot:spring-boot-starter-parent:3.2.5`

Starters / libraries (no versions — managed by parent except where noted):

```
spring-boot-starter-web
spring-boot-starter-thymeleaf
spring-boot-starter-data-jpa
spring-boot-starter-security
spring-boot-starter-validation
spring-boot-starter-aop
spring-boot-devtools                          (scope: runtime, optional)
nz.net.ultraq.thymeleaf:thymeleaf-layout-dialect:3.3.0
org.thymeleaf.extras:thymeleaf-extras-springsecurity6
com.h2database:h2                             (scope: runtime)
org.springdoc:springdoc-openapi-starter-webmvc-ui:2.5.0
jakarta.xml.bind:jakarta.xml.bind-api         (only if XML on REST is implemented; otherwise omit — JSON-only per decision §3.1)
spring-boot-starter-test                      (scope: test)
org.springframework.security:spring-security-test (scope: test)
```

`org.webjars` (Bootstrap, jQuery) are **optional**; frontend (t5) may choose plain CSS to replace `sticky-footer-navbar.css` + `style.css`. Webjars are recommended:
```
org.webjars:bootstrap:5.3.3
org.webjars:webjars-locator-core
```

---

## 2. Package Layout (under `petstore-new/`)

Root layout:

```
petstore-new/
├── pom.xml
├── README.md
├── data/                              (H2 file DB — gitignored)
├── src/
│   ├── main/
│   │   ├── java/org/agoncal/application/petstore/
│   │   │   ├── PetstoreApplication.java                 ← @SpringBootApplication main
│   │   │   ├── config/                                  ← @Configuration beans
│   │   │   │   ├── SecurityConfig.java
│   │   │   │   ├── WebMvcConfig.java                   ← LocaleResolver, LocaleChangeInterceptor, static resource handlers
│   │   │   │   ├── OpenApiConfig.java                   ← OpenAPI bean (title, version, contact)
│   │   │   │   └── AppProperties.java                   ← @ConfigurationProperties("petstore") binding for config.properties keys
│   │   │   ├── model/                                   ← JPA entities (preserved verbatim from src/main/java/.../model)
│   │   │   │   ├── Address.java                         (@Embeddable)
│   │   │   │   ├── Category.java
│   │   │   │   ├── Country.java
│   │   │   │   ├── CreditCard.java                      (@Embeddable)
│   │   │   │   ├── CreditCardConverter.java             (AttributeConverter — preserved)
│   │   │   │   ├── CreditCardType.java                  (enum)
│   │   │   │   ├── Customer.java
│   │   │   │   ├── Item.java
│   │   │   │   ├── OrderLine.java
│   │   │   │   ├── Product.java
│   │   │   │   ├── PurchaseOrder.java
│   │   │   │   └── UserRole.java                        (enum)
│   │   │   ├── repository/                              ← Spring Data JPA repositories
│   │   │   │   ├── CategoryRepository.java
│   │   │   │   ├── CountryRepository.java
│   │   │   │   ├── CustomerRepository.java
│   │   │   │   ├── ItemRepository.java
│   │   │   │   ├── ProductRepository.java
│   │   │   │   ├── OrderLineRepository.java
│   │   │   │   └── PurchaseOrderRepository.java
│   │   │   ├── service/                                 ← @Service, @Transactional
│   │   │   │   ├── CatalogService.java                  ← replaces source's CatalogService (admin-side cross-cutting catalog mgmt)
│   │   │   │   ├── CategoryService.java
│   │   │   │   ├── CountryService.java
│   │   │   │   ├── CustomerService.java                 ← also implements UserDetailsService (or own one; see §3.4)
│   │   │   │   ├── ItemService.java
│   │   │   │   ├── OrderLineService.java
│   │   │   │   ├── ProductService.java
│   │   │   │   └── PurchaseOrderService.java
│   │   │   ├── security/                                ← Spring Security plumbing
│   │   │   │   ├── PetstoreUserDetailsService.java      ← loads Customer by login → UserDetails (SHA-256 hash via custom encoder)
│   │   │   │   ├── Sha256Base64PasswordEncoder.java     ← preserves source's digest format
│   │   │   │   └── (SecurityConfig.java lives in config/)
│   │   │   ├── validation/
│   │   │   │   └── constraints/                         ← custom Jakarta Validation constraints (preserved from constraints/)
│   │   │   │       ├── Email.java
│   │   │   │       ├── Login.java
│   │   │   │       ├── NotEmpty.java
│   │   │   │       └── Price.java
│   │   │   ├── web/
│   │   │   │   ├── mvc/                                 ← Thymeleaf-rendering @Controller (server-side HTML)
│   │   │   │   │   ├── shopping/
│   │   │   │   │   │   ├── HomeController.java          ← "/" → redirect to /shopping/main
│   │   │   │   │   │   ├── CatalogController.java       ← /shopping/categories/{name}, /shopping/products/{id}/items, /shopping/items/{id}, /shopping/search
│   │   │   │   │   │   ├── AccountController.java       ← /signon, /signup, /createaccount, /showaccount, /updateaccount, /logout
│   │   │   │   │   │   ├── CartController.java          ← /cart, /cart/add/{itemId}, /cart/remove/{lineIdx}, /cart/update, /cart/checkout
│   │   │   │   │   │   └── OrderController.java         ← /confirmorder (GET prep, POST confirm), /orderconfirmed/{orderId}
│   │   │   │   │   ├── admin/
│   │   │   │   │   │   ├── CategoryAdminController.java ← /admin/category/{search|create|view/{id}|update|delete}
│   │   │   │   │   │   ├── CountryAdminController.java
│   │   │   │   │   │   ├── CustomerAdminController.java
│   │   │   │   │   │   ├── ItemAdminController.java
│   │   │   │   │   │   ├── ProductAdminController.java
│   │   │   │   │   │   └── PurchaseOrderAdminController.java
│   │   │   │   │   ├── support/
│   │   │   │   │   │   ├── ShoppingCart.java            ← @Component @SessionScope, holds List<ShoppingCartItem>
│   │   │   │   │   │   ├── ShoppingCartItem.java        ← POJO (preserved from view.shopping.ShoppingCartItem)
│   │   │   │   │   │   └── LocaleController.java        ← /locale/{lang} → switch + redirect (replaces LocaleBean)
│   │   │   │   │   └── GlobalExceptionHandler.java      ← @ControllerAdvice → friendly localized error page (REQ-111)
│   │   │   │   └── rest/                                ← @RestController under /rest
│   │   │   │       ├── CategoryRestController.java
│   │   │   │       ├── CountryRestController.java
│   │   │   │       ├── CustomerRestController.java
│   │   │   │       ├── ItemRestController.java
│   │   │   │       ├── ProductRestController.java
│   │   │   │       └── RestExceptionHandler.java        ← @RestControllerAdvice → maps OptimisticLockException→409, NoSuchElementException→404, ValidationException→400
│   │   │   ├── aop/
│   │   │   │   ├── Loggable.java                        ← marker annotation (preserved name, retention RUNTIME, target TYPE+METHOD)
│   │   │   │   └── LoggingAspect.java                   ← @Aspect @Around("@within(Loggable) || @annotation(Loggable)") — entering/exiting logs
│   │   │   ├── exception/
│   │   │   │   └── ValidationException.java             ← preserved (renamed package only)
│   │   │   └── util/
│   │   │       └── NumberFormatHelper.java              ← optional helper (e.g., USD currency formatter), replaces NumberProducer
│   │   └── resources/
│   │       ├── application.yml                          ← see §6
│   │       ├── application-test.yml                     ← H2 in-memory profile
│   │       ├── messages.properties                      ← renamed from Messages.properties (Spring convention is lower-case base name)
│   │       ├── messages_fr.properties
│   │       ├── ValidationMessages.properties            ← Jakarta Validation default base name — keep title-case
│   │       ├── ValidationMessages_fr.properties
│   │       ├── data.sql                                 ← copy of init_db.sql (run once after schema create — see §3.2)
│   │       ├── static/
│   │       │   ├── css/style.css
│   │       │   ├── css/sticky-footer-navbar.css
│   │       │   ├── icons/…                              (copied from src/main/webapp/resources/icons/)
│   │       │   └── images/…                             (copied from src/main/webapp/resources/images/)
│   │       └── templates/                               ← Thymeleaf views
│   │           ├── layout/
│   │           │   ├── shopping.html                    ← shopping layout (replaces templateShopping.xhtml)
│   │           │   ├── admin.html                       ← admin/CRUD layout (replaces templateCRUD.xhtml)
│   │           │   └── base.html                        ← top-level layout (replaces template.xhtml)
│   │           ├── fragments/
│   │           │   └── paginator.html                   ← replaces resources/templates/paginator.xhtml
│   │           ├── error.html                           ← REQ-111 default error
│   │           ├── shopping/
│   │           │   ├── main.html
│   │           │   ├── signon.html
│   │           │   ├── createaccount.html
│   │           │   ├── showaccount.html
│   │           │   ├── updateaccount.html
│   │           │   ├── showproducts.html
│   │           │   ├── showitems.html
│   │           │   ├── showitem.html
│   │           │   ├── searchresult.html
│   │           │   ├── showcart.html
│   │           │   ├── confirmorder.html
│   │           │   └── orderconfirmed.html
│   │           └── admin/
│   │               ├── category/{search,create,view}.html
│   │               ├── country/{search,create,view}.html
│   │               ├── customer/{search,create,view}.html
│   │               ├── item/{search,create,view}.html
│   │               ├── product/{search,create,view}.html
│   │               └── purchaseOrder/{search,view}.html       (no create — matches source)
│   └── test/java/org/agoncal/application/petstore/     (tester owns contents)
└── .gitignore
```

**Naming conventions** (binding for t3/t4/t5):
- Entities, fields, columns, named queries: **byte-for-byte preserved** from source (except `javax.*`→`jakarta.*` imports).
- Repository methods: derived query syntax where possible; `@Query` with the original JPQL when the named query is non-trivial (e.g. `Item.search`).
- Controller URL paths: `/shopping/**` for public, `/admin/**` for admin, `/rest/**` for REST. Keep paths in plural-noun form to match source (`/admin/category`, not `/admin/categories`) so existing `init_db.sql`-derived links work.
- Thymeleaf templates: kebab-case if multi-word; otherwise lowercase. View name from controller = path under `templates/` without `.html`.

---

## 3. Key Decisions

### 3.1 REST content negotiation — **JSON-only**

- Decision: REST controllers produce/consume `application/json` only. `application/xml` from the source is dropped (REQ-062 marks it optional).
- Rationale: Jackson is already in `spring-boot-starter-web`; XML would require `jackson-dataformat-xml` and double-annotation maintenance with zero observed consumer. springdoc OpenAPI also defaults to JSON.
- Risk: any external XML consumer breaks. **Mitigation**: documented in OpenAPI; HIGH severity flag for anyone re-introducing XML.

### 3.2 Password hashing — **preserve SHA-256 + Base64**

- Decision: keep the source's algorithm: `Base64.encode(SHA-256(plaintext))`. Implement as a `PasswordEncoder` named `Sha256Base64PasswordEncoder` (under `security/`):
  ```
  encode(raw)        → java.util.Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(UTF_8)))
  matches(raw, hash) → MessageDigest.isEqual(encode(raw).getBytes(), hash.getBytes())
  ```
- Rationale: REQ-014/REQ-071 allow either preserve-or-upgrade. **The shipped `init_db.sql` (~53 KB) contains pre-hashed passwords for `user/user` and `admin/admin` using this exact scheme.** Switching to BCrypt would require regenerating those hashes inside `init_db.sql`, expanding scope. Preserving is the lower-risk path.
- Risk: SHA-256 without salt is weak against rainbow tables (MEDIUM). **Mitigation**: documented; security (audit role) is informed. Upgrade to BCrypt is a follow-up task outside this run.
- `Customer.@PrePersist digestPassword()`: **remove** from the entity (do not double-hash). All hashing flows through Spring Security's `PasswordEncoder` at the service layer (`CustomerService.createCustomer` calls `passwordEncoder.encode(rawPassword)` before persist).
  - **Override warning to t3**: when copying `Customer.java`, delete the `@PrePersist` body that calls `digestPassword()`. Keep the method `private static String digestPassword(String password)` removed entirely.

### 3.3 Session-scoped state — **`ShoppingCart` as `@SessionScope` Spring bean**

- Decision: Replace EE conversation-scope (`@ConversationScoped`) with `@SessionScope @Component` for `ShoppingCart`. The cart lives for the HTTP session; checkout success calls `shoppingCart.clear()`.
- `loggedinCustomer` is **not** a separate bean — derive it on demand via `SecurityContextHolder.getContext().getAuthentication().getName()` → `CustomerRepository.findByLogin(...)` (memoize per-request if needed). This avoids dual sources of truth.
- `LocaleBean` → `SessionLocaleResolver` (default to `Locale.ENGLISH`).
- `DebugBean` (development debug screen) → **dropped**. Replaced by Spring Boot Actuator endpoints if developer needs them (opt-in via `spring-boot-starter-actuator`, not added by default).

### 3.4 Thymeleaf layout — **layout-dialect with `layout:decorate`**

- Decision: use `nz.net.ultraq.thymeleaf:thymeleaf-layout-dialect`. Each page declares `<html layout:decorate="~{layout/shopping}">` (or `admin`) and overrides `<div layout:fragment="content">`.
- Three layouts (mirror source's three `.xhtml` templates):
  - `layout/base.html` — outer HTML skeleton, header (logo + locale flags + login/logout link via `sec:authorize`), footer.
  - `layout/shopping.html` — decorates `base`, adds left-nav category list (5 hard-coded categories from REQ-002).
  - `layout/admin.html` — decorates `base`, adds CRUD breadcrumb and `entity` selector.
- Reusable fragments under `templates/fragments/`:
  - `paginator.html` → `<div th:fragment="paginator(page)">` rendering prev/next on a `Page<?>`.
- Security tags: `xmlns:sec="http://www.thymeleaf.org/extras/spring-security"` + `sec:authorize="isAuthenticated()"` to hide/show Add-to-Cart (REQ-008/075).

### 3.5 Database & schema — **H2 file mode, recreate-on-startup, load init_db.sql**

- Decision: H2 file-mode by default (data persists between runs); H2 in-memory for tests.
- JPA / Hibernate:
  - `spring.jpa.hibernate.ddl-auto=create-drop` → schema rebuilt every boot.
  - `spring.jpa.defer-datasource-initialization=true` → wait for Hibernate, THEN run `data.sql`.
  - `spring.sql.init.mode=always` and `spring.sql.init.data-locations=classpath:data.sql`.
- `init_db.sql` from `src/main/resources/init_db.sql` is **copied verbatim** to `petstore-new/src/main/resources/data.sql`. **Open issue for t3 to verify**: source SQL syntax. Use `MODE=LEGACY` on the H2 JDBC URL; if any statement still fails on H2, t3 escalates `[notify:architect]` rather than rewriting blindly.
- Connection: `jdbc:h2:file:./data/petstoredb;DB_CLOSE_DELAY=-1;MODE=LEGACY;AUTO_SERVER=TRUE`.
- No Flyway/Liquibase — overkill for a demo and the source has none.

### 3.6 Cart vs Order semantics

- `ShoppingCartItem` is a non-entity POJO (preserved). On checkout, `PurchaseOrderService.createOrder(customer, deliveryAddress, creditCard, cartItems)` merges customer + items, re-fetches `Country` by `isoCode`, builds `Set<OrderLine>` (one per cart item), then `purchaseOrderRepository.save(order)`. Throws `ValidationException("Shopping cart is empty")` if cart is empty (REQ-039).

### 3.7 Optimistic locking → HTTP 409

- Both `OptimisticLockException` and `OptimisticLockingFailureException` mapped to HTTP `409 Conflict` in `RestExceptionHandler` (REQ-065/092/SC-007).

### 3.8 Path parameter regex

- REQ-067 requires numeric ids only. Implement via Spring's URI template regex: `@GetMapping("/rest/categories/{id:\\d+}")`. Non-numeric paths fall through to 404 default.

### 3.9 `@Loggable` AOP

- Annotation moved to `org.agoncal.application.petstore.aop.Loggable` (retain class name).
- Aspect uses `@Around("@within(org.agoncal.application.petstore.aop.Loggable) || @annotation(org.agoncal.application.petstore.aop.Loggable)")`. Log format: `Entering: ClassName.method(args) → Exiting: ClassName.method, took Xms`. Logger named per target class.
- Apply `@Loggable` to every `@Service` class and every controller class to match source coverage (REQ-110).

### 3.10 Error surface (REQ-111)

- `GlobalExceptionHandler` (`@ControllerAdvice`):
  - `@ExceptionHandler(Throwable)` → renders `templates/error.html` with a localized `errorMessage` model attribute. Status 500.
  - `@ExceptionHandler(ValidationException)` → flash attribute message + redirect back, mirroring source's `@CatchException` behavior on backing beans.
  - `@ExceptionHandler(AccessDeniedException)` → 403 page.
- `RestExceptionHandler` (`@RestControllerAdvice`, separate so HTML and JSON paths are independent):
  - `MethodArgumentNotValidException` / `ConstraintViolationException` → 400 with `{ "errors": [...] }`.
  - `OptimisticLockingFailureException` / `OptimisticLockException` → 409 with `{ "error": "stale version" }`.
  - `NoSuchElementException` / `EntityNotFoundException` → 404 empty body.
  - `ValidationException` (custom) → 400 with message.

---

## 4. EE → Spring Component Mapping (Authoritative)

### 4.1 JPA model — preserve

| Source (`src/main/java/org/agoncal/application/petstore/model/*.java`) | Target (`petstore-new/src/main/java/org/agoncal/application/petstore/model/*.java`) | Notes |
|---|---|---|
| `Address.java` | `model/Address.java` | `javax.persistence` → `jakarta.persistence`; keep `@Embeddable`, fields, column names. |
| `Category.java` | `model/Category.java` | Keep `@NamedQueries` (`Category.findAll`, `Category.findByName`). |
| `Country.java` | `model/Country.java` | Keep field/column names (`iso_code`, `iso3`, `numcode`). |
| `CreditCard.java` | `model/CreditCard.java` | `@Embeddable`. |
| `CreditCardConverter.java` | `model/CreditCardConverter.java` | `jakarta.persistence.AttributeConverter` — preserve. |
| `CreditCardType.java` | `model/CreditCardType.java` | enum. |
| `Customer.java` | `model/Customer.java` | **Remove `@PrePersist digestPassword()` body**; hashing moved to service layer. Keep `@PostLoad/@PostPersist/@PostUpdate` for `age`. Keep `@NamedQueries`. |
| `Item.java` | `model/Item.java` | Keep named queries `Item.findAll`, `Item.findByProductId`, `Item.search`. |
| `OrderLine.java` | `model/OrderLine.java` | Keep `@Min(1)`. |
| `Product.java` | `model/Product.java` | Keep named queries. |
| `PurchaseOrder.java` | `model/PurchaseOrder.java` | Keep `@PrePersist orderDate=today`. Table name `purchase_order`, join table `t_order_order_line`. |
| `UserRole.java` | `model/UserRole.java` | enum (`USER`, `ADMIN`). |

### 4.2 Custom validation constraints — preserve

| Source `constraints/*.java` | Target `validation/constraints/*.java` | Notes |
|---|---|---|
| `Email.java` | `validation/constraints/Email.java` | Re-import `jakarta.validation.*`. Keep validator class inner. |
| `Login.java` | `validation/constraints/Login.java` | Length 1–10. |
| `NotEmpty.java` | `validation/constraints/NotEmpty.java` | Source's own — not Jakarta's `@NotEmpty`. Keep the source semantics. |
| `Price.java` | `validation/constraints/Price.java` | Non-null positive. |

`META-INF/validation.xml` from source is **not copied** — Spring Boot auto-configures the validator factory. Custom constraint discovery is automatic via classpath scanning.

### 4.3 Exception

| Source | Target | Notes |
|---|---|---|
| `exceptions/ValidationException.java` | `exception/ValidationException.java` | Singular `exception/` package per Java convention. Class name preserved. |

### 4.4 EJB services → Spring `@Service`

All `@Stateless` → `@Service @Transactional`. EJB CMT semantics map directly (each public method = REQUIRED tx). Inject repositories via constructor.

| Source `service/*.java` | Target `service/*.java` | Spring annotations | Notes |
|---|---|---|---|
| `AbstractService.java` | (drop) | — | Replaced by Spring Data JPA. Pagination via `Pageable`. |
| `CatalogService.java` | `service/CatalogService.java` | `@Service @Transactional @Loggable` | Wraps `CategoryRepository`/`ProductRepository`/`ItemRepository` for admin-side cross-entity ops used by source's `CatalogService`. |
| `CategoryService.java` | `service/CategoryService.java` | `@Service @Transactional @Loggable` | Search-by-example reimplemented via `CategoryRepository` derived methods + `Specification<Category>` for case-insensitive `LIKE` on `name`/`description`. |
| `CountryService.java` | `service/CountryService.java` | `@Service @Transactional @Loggable` | List-all only (matches source admin). |
| `CustomerService.java` | `service/CustomerService.java` | `@Service @Transactional @Loggable` | Plus method `createCustomer(Customer, rawPassword)` that hashes via `PasswordEncoder`. Implements `UserDetailsService` directly OR delegates to `PetstoreUserDetailsService` (t4 picks; preference: separate class for SRP). `findCustomer(login, password)` from source is **removed** — Spring Security handles credential verification. |
| `ItemService.java` | `service/ItemService.java` | `@Service @Transactional @Loggable` | Implements `Item.search` named query (preserved). |
| `OrderLineService.java` | `service/OrderLineService.java` | `@Service @Transactional @Loggable` | |
| `ProductService.java` | `service/ProductService.java` | `@Service @Transactional @Loggable` | `findProductsByCategoryName(String)` preserves `Product.findByCategoryName`. |
| `PurchaseOrderService.java` | `service/PurchaseOrderService.java` | `@Service @Transactional @Loggable` | `createOrder(...)` — see §3.6. |
| `InventoryService.java`, `ShippingService.java`, `StatisticService.java`, `ComputablePurchaseOrder.java`, `PurchaseOrderDecorator.java` | (drop) | — | t1-analyst confirmed these are empty placeholders. No observable behavior. |

### 4.5 JAX-RS endpoints → Spring `@RestController`

`rest/RestApplication.java` (`@ApplicationPath("/rest")`) → **drop**; replaced by `server.servlet.context-path=/` + `@RequestMapping("/rest/...")` on each controller (REQ-060/061).

| Source `rest/*.java` | Target `web/rest/*.java` | Path | Notes |
|---|---|---|---|
| `CategoryEndpoint.java` | `web/rest/CategoryRestController.java` | `/rest/categories` | POST/GET-id/GET-list (with `start`,`max`)/PUT/DELETE. |
| `CountryEndpoint.java` | `web/rest/CountryRestController.java` | `/rest/countries` | same. |
| `CustomerEndpoint.java` | `web/rest/CustomerRestController.java` | `/rest/customers` | list eagerly fetches `homeAddress.country` (use `@EntityGraph` on repository method). |
| `ItemEndpoint.java` | `web/rest/ItemRestController.java` | `/rest/items` | list eagerly fetches `product`. |
| `ProductEndpoint.java` | `web/rest/ProductRestController.java` | `/rest/products` | list eagerly fetches `category`. |

Path id pattern `{id:\\d+}` on every id-bearing method. Pagination via explicit `@RequestParam(name="start", required=false)` + `max` (NOT Spring `Pageable`, since the contract is `start/max`, not `page/size` — REQ-064).

### 4.6 CDI producers / qualifiers

| Source | Target | Notes |
|---|---|---|
| `security/LoginContextProducer.java` | (drop) | JAAS removed; Spring Security replaces. |
| `security/SimpleCallbackHandler.java` | (drop) | Ditto. |
| `security/SimpleLoginModule.java` | `security/PetstoreUserDetailsService.java` | Spring `UserDetailsService` → `loadUserByUsername(login)` → `CustomerRepository.findByLogin(login).map(c → User.withUsername(c.getLogin()).password(c.getPassword()).roles(c.getRole().name()).build())`. Password verification: `Sha256Base64PasswordEncoder` (§3.2). |
| `util/ConfigProperty.java` (qualifier) | (drop) | Replaced by `@Value("${petstore.xxx}")` or `AppProperties`. |
| `util/ConfigPropertyProducer.java` | (drop) | Replaced by Spring `@ConfigurationProperties` (config keys in `application.yml`). |
| `util/DatabaseProducer.java` | (drop) | Replaced by Spring Boot auto-config DataSource + `application.yml`. |
| `util/LoggingProducer.java` | (drop) | Replaced by per-class SLF4J `LoggerFactory.getLogger(...)`. |
| `util/NumberProducer.java` | (drop or `util/NumberFormatHelper.java`) | Optional static helper for `$` currency formatting. Frontend may prefer Thymeleaf `#numbers.formatCurrency`. |
| `util/Vat.java`, `util/Discount.java` | (drop) | Empty qualifiers; no implementation. |

### 4.7 CDI interceptors

| Source | Target | Notes |
|---|---|---|
| `util/Loggable.java` (annotation) | `aop/Loggable.java` | Preserve. Retention `RUNTIME`, target `TYPE,METHOD`. |
| `util/LoggingInterceptor.java` | `aop/LoggingAspect.java` | Spring AOP `@Aspect` (§3.9). |
| `view/CatchException.java` (annotation) | (drop) | Folded into `GlobalExceptionHandler`. |
| `view/ExceptionInterceptor.java` | `web/mvc/GlobalExceptionHandler.java` | `@ControllerAdvice` (§3.10). |
| `view/LoggedIn.java` (qualifier) | (drop) | Replaced by `SecurityContextHolder` lookup. |

### 4.8 JSF backing beans → Spring MVC `@Controller`

Source view beans split across `view/shopping/` and `view/admin/`. Target controllers split mirroring this.

| Source backing bean | Target controller | URLs (Thymeleaf renders) |
|---|---|---|
| `view/AbstractBean.java` | (drop) | Pagination helpers replaced by `Page<?>`. |
| `view/DebugBean.java` | (drop) | See §3.3. |
| `view/LocaleBean.java` | `web/mvc/shopping/support/LocaleController.java` | `GET /locale/{lang}` → set session locale and redirect to `Referer`. |
| `view/ViewUtils.java` | (drop or fold into Thymeleaf utility) | Helper methods replaced by Thymeleaf expression utilities. |
| `view/shopping/AccountBean.java` | `web/mvc/shopping/AccountController.java` | `GET /signon`, `POST /signon` (Spring Security handles), `GET/POST /signup`, `GET/POST /createaccount`, `GET /showaccount`, `GET/POST /updateaccount`, `POST /logout` (Spring Security). |
| `view/shopping/CatalogBean.java` | `web/mvc/shopping/CatalogController.java` | `GET /shopping/main`, `GET /shopping/categories/{name}`, `GET /shopping/products/{id}/items`, `GET /shopping/items/{id}`, `GET /shopping/search?keyword=…` |
| `view/shopping/CredentialsBean.java` | (folded into) `AccountController` | Form-backing DTO `CredentialsForm`. |
| `view/shopping/ShoppingCartBean.java` | `web/mvc/shopping/CartController.java` + `web/mvc/shopping/support/ShoppingCart.java` | `GET /cart`, `POST /cart/add/{itemId}`, `POST /cart/remove/{lineIdx}`, `POST /cart/update`, `GET /cart/checkout`. |
| `view/shopping/ShoppingCartItem.java` | `web/mvc/shopping/support/ShoppingCartItem.java` | POJO preserved. |
| `view/admin/CategoryBean.java` | `web/mvc/admin/CategoryAdminController.java` | `GET /admin/category/search`, `POST /admin/category/search`, `GET /admin/category/create`, `POST /admin/category/create`, `GET /admin/category/view/{id}`, `POST /admin/category/update`, `POST /admin/category/delete/{id}`. |
| `view/admin/CountryBean.java` | `web/mvc/admin/CountryAdminController.java` | analogous. |
| `view/admin/CustomerBean.java` | `web/mvc/admin/CustomerAdminController.java` | analogous; search filters per REQ-051. |
| `view/admin/ItemBean.java` | `web/mvc/admin/ItemAdminController.java` | list-all search per REQ-051. |
| `view/admin/OrderLineBean.java` | (drop) | OrderLines viewed only through PurchaseOrder admin (matches source — no standalone admin/orderLine views exist). |
| `view/admin/ProductBean.java` | `web/mvc/admin/ProductAdminController.java` | analogous. |
| `view/admin/PurchaseOrderBean.java` | `web/mvc/admin/PurchaseOrderAdminController.java` | search filters per REQ-051; no create page. |

### 4.9 Facelets `.xhtml` → Thymeleaf `.html`

| Source view | Target template | Layout |
|---|---|---|
| `webapp/index.html` | (drop) | Replaced by `HomeController` redirect (REQ-001). |
| `webapp/error.xhtml` | `templates/error.html` | base |
| `webapp/debug.xhtml` | (drop) | |
| `webapp/resources/templates/template.xhtml` | `templates/layout/base.html` | — |
| `webapp/resources/templates/templateShopping.xhtml` | `templates/layout/shopping.html` | decorates base |
| `webapp/resources/templates/templateCRUD.xhtml` | `templates/layout/admin.html` | decorates base |
| `webapp/resources/templates/paginator.xhtml` | `templates/fragments/paginator.html` | fragment |
| `webapp/shopping/main.xhtml` | `templates/shopping/main.html` | shopping |
| `webapp/shopping/signon.xhtml` | `templates/shopping/signon.html` | shopping |
| `webapp/shopping/createaccount.xhtml` | `templates/shopping/createaccount.html` | shopping |
| `webapp/shopping/showaccount.xhtml` | `templates/shopping/showaccount.html` | shopping |
| `webapp/shopping/updateaccount.xhtml` | `templates/shopping/updateaccount.html` | shopping |
| `webapp/shopping/showproducts.xhtml` | `templates/shopping/showproducts.html` | shopping |
| `webapp/shopping/showitems.xhtml` | `templates/shopping/showitems.html` | shopping |
| `webapp/shopping/showitem.xhtml` | `templates/shopping/showitem.html` | shopping |
| `webapp/shopping/searchresult.xhtml` | `templates/shopping/searchresult.html` | shopping |
| `webapp/shopping/showcart.xhtml` | `templates/shopping/showcart.html` | shopping |
| `webapp/shopping/confirmorder.xhtml` | `templates/shopping/confirmorder.html` | shopping |
| `webapp/shopping/orderconfirmed.xhtml` | `templates/shopping/orderconfirmed.html` | shopping |
| `webapp/admin/{entity}/{search,create,view}.xhtml` (×17) | `templates/admin/{entity}/{search,create,view}.html` | admin |

### 4.10 Configuration files

| Source | Target | Notes |
|---|---|---|
| `WEB-INF/web.xml` | (drop) | Spring Boot auto-config. Session timeout via `server.servlet.session.timeout=30m`. |
| `WEB-INF/beans.xml` | (drop) | CDI removed. |
| `WEB-INF/faces-config.xml` | (drop) | JSF removed. |
| `META-INF/persistence.xml` | (drop) | Replaced by `application.yml` `spring.datasource` + `spring.jpa`. |
| `META-INF/validation.xml` | (drop) | Spring Boot auto-config. |
| `resources/config.properties` | `application.yml` (key `petstore.*`) | Bind via `AppProperties`. |
| `resources/logging.properties` | `application.yml` (key `logging.level.*`) | |
| `resources/petstore-test.login` | (drop) | JAAS LoginModule config — removed. |
| `resources/Messages*.properties` | `resources/messages*.properties` (lowercase) | Spring `ResourceBundleMessageSource` default. |
| `resources/ValidationMessages*.properties` | preserved (Jakarta default base name). | |
| `resources/init_db.sql` | `resources/data.sql` | §3.5. |

### 4.11 Static resources

| Source | Target |
|---|---|
| `webapp/resources/css/*.css` | `resources/static/css/*.css` |
| `webapp/resources/icons/*` | `resources/static/icons/*` |
| `webapp/resources/images/*` | `resources/static/images/*` (REQ-115) |
| `webapp/resources/favicon.gif`, `splash.gif` | `resources/static/*` |
| `webapp/swagger.json` | (drop) | Replaced by springdoc-openapi runtime generation. |

### 4.12 Other source files

| Source | Target | Notes |
|---|---|---|
| `webapp/WEB-INF/classes/META-INF/forge.taglib.xml` | (drop) | JBoss Forge artifact; irrelevant. |
| `main/forge/generate.fsh` | (drop) | Forge scaffolding script. |
| `main/docker/postgresql.yml` | (drop) | Not used by rewrite (H2). |

---

## 5. Repository Layer (Spring Data JPA)

All repositories extend `JpaRepository<T, Long>` + `JpaSpecificationExecutor<T>` (for example-based admin filters).

| Repository | Custom methods (signatures) |
|---|---|
| `CategoryRepository` | `Optional<Category> findByName(String name);` |
| `CountryRepository` | `Optional<Country> findByIsoCode(String isoCode);` |
| `CustomerRepository` | `Optional<Customer> findByLogin(String login);` <br> `@EntityGraph(attributePaths = "homeAddress.country") List<Customer> findAllWithCountry(Pageable p);` (or use `@Query`) |
| `ItemRepository` | `List<Item> findByProductId(Long productId);` <br> `@Query("SELECT i FROM Item i WHERE LOWER(i.name) LIKE LOWER(CONCAT('%', :kw, '%')) OR LOWER(i.product.name) LIKE LOWER(CONCAT('%', :kw, '%')) ORDER BY i.product.category.name, i.product.name") List<Item> search(@Param("kw") String keyword);` |
| `ProductRepository` | `List<Product> findByCategoryName(String name);` <br> `@EntityGraph(attributePaths = "category") List<Product> findAllWithCategory(Pageable p);` |
| `OrderLineRepository` | (none beyond CRUD) |
| `PurchaseOrderRepository` | `JpaSpecificationExecutor` for admin filters on `deliveryAddress.{street1,street2,city,state,zipcode}`. |

Named queries on entities are still parsed by Hibernate; repositories may use derived names that match the named-query result for clarity.

---

## 6. Runtime Configuration (`application.yml`)

```yaml
spring:
  application:
    name: petstore-new
  datasource:
    url: jdbc:h2:file:./data/petstoredb;DB_CLOSE_DELAY=-1;MODE=LEGACY;AUTO_SERVER=TRUE
    driver-class-name: org.h2.Driver
    username: sa
    password: ""
  jpa:
    hibernate:
      ddl-auto: create-drop
    defer-datasource-initialization: true
    open-in-view: false
    properties:
      hibernate.format_sql: true
      hibernate.dialect: org.hibernate.dialect.H2Dialect
  sql:
    init:
      mode: always
      data-locations: classpath:data.sql
      continue-on-error: false
  thymeleaf:
    cache: false
  messages:
    basename: messages
    fallback-to-system-locale: false
    encoding: UTF-8
  web:
    locale-resolver: session
  mvc:
    hiddenmethod:
      filter:
        enabled: true     # support <input type="hidden" name="_method" value="DELETE"> in Thymeleaf forms
server:
  port: 8080
  servlet:
    session:
      timeout: 30m        # REQ-078
springdoc:
  swagger-ui:
    path: /swagger-ui.html
  api-docs:
    path: /v3/api-docs
logging:
  level:
    org.agoncal.application.petstore: INFO
    org.springframework.security: INFO
petstore:
  app-name: Petstore
  app-version: 1.0.0

---
# test profile
spring:
  config:
    activate:
      on-profile: test
  datasource:
    url: jdbc:h2:mem:petstoredb;DB_CLOSE_DELAY=-1;MODE=LEGACY
  thymeleaf:
    cache: false
```

---

## 7. Security Configuration Outline

`config/SecurityConfig.java` (binding pseudocode for t4):

```
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
class SecurityConfig {

  @Bean PasswordEncoder passwordEncoder() {
    return new Sha256Base64PasswordEncoder();             // §3.2
  }

  @Bean SecurityFilterChain restChain(HttpSecurity http) { // first by @Order(1)
    return http
      .securityMatcher("/rest/**")
      .csrf(csrf -> csrf.disable())                        // §3.1 — REST is stateless from browser perspective
      .sessionManagement(sm -> sm.sessionCreationPolicy(STATELESS))
      .httpBasic(Customizer.withDefaults())                // HTTP Basic for REST clients
      .authorizeHttpRequests(a -> a.anyRequest().permitAll()) // REST endpoints currently public in source — preserve
      .build();
  }

  @Bean SecurityFilterChain webChain(HttpSecurity http) {  // @Order(2)
    return http
      .authorizeHttpRequests(a -> a
        .requestMatchers("/", "/shopping/**", "/signon", "/signup",
                         "/createaccount", "/locale/**",
                         "/css/**", "/icons/**", "/images/**",
                         "/webjars/**", "/v3/api-docs/**", "/swagger-ui/**",
                         "/h2-console/**").permitAll()
        .requestMatchers("/admin/**").hasRole("ADMIN")        // REQ-080
        .requestMatchers("/cart/**", "/confirmorder/**",
                         "/orderconfirmed/**", "/showaccount",
                         "/updateaccount").authenticated()
        .anyRequest().authenticated())
      .formLogin(f -> f.loginPage("/signon").loginProcessingUrl("/signon")
                       .defaultSuccessUrl("/shopping/main", true)
                       .failureUrl("/signon?error").permitAll())
      .logout(l -> l.logoutUrl("/logout").logoutSuccessUrl("/shopping/main?loggedout").permitAll())
      .csrf(Customizer.withDefaults())                       // REQ-079
      .exceptionHandling(eh -> eh.accessDeniedPage("/error/403"))
      .build();
  }
}
```

Notes for t4:
- REST chain MUST be `@Order(1)` and use `securityMatcher("/rest/**")` so `/rest/**` paths never hit the form-login chain.
- `Sha256Base64PasswordEncoder` is provided by architect's spec in §3.2 — implement exactly.
- `PetstoreUserDetailsService` is the only `UserDetailsService` bean; Spring Boot wires it automatically.

---

## 8. Migration Risks

| ID | Severity | Risk | Mitigation |
|---|---|---|---|
| R1 | **HIGH** | `init_db.sql` may contain MySQL/Derby syntax that H2 rejects even in `MODE=LEGACY` (e.g., `AUTO_INCREMENT`, specific date literals). | t3 runs the seed early; on first failure, `[notify:architect]` with the failing statement. Architect decides: rewrite the offending lines OR switch H2 mode. Do NOT silently regenerate hashes or change schema. |
| R2 | **HIGH** | SHA-256 hash mismatch — if anyone double-hashes (e.g. forgets to remove `@PrePersist digestPassword()`), `user/user` and `admin/admin` won't authenticate. | Spec §3.2: `@PrePersist` body **removed** in `Customer.java`. Hashing only in `CustomerService.createCustomer`. Tester (t6) verifies SC-005. |
| R3 | MEDIUM | `Item.search` named query uses portable JPQL but relies on Hibernate-specific `UPPER` semantics. | Reimplemented in `ItemRepository.search` with `LOWER(...)` for portability; result-set order preserved. |
| R4 | MEDIUM | `Customer.@PostLoad` derives `age` from `dateOfBirth`. Spring Data JPA may proxy entities differently; `age` may need to become a `@Transient` derived getter. | t4 verifies `Customer.getAge()` returns correct value in show-account view. If the callback approach breaks, switch to transient getter (REQ-019 allows). |
| R5 | MEDIUM | Conversation scope → session scope: cart now lives 30 min after last activity rather than per "conversation". | Acceptable behavior change; cart cleared on order confirm. Tester verifies REQ-030. |
| R6 | LOW | `MODE=LEGACY` H2 setting allows MySQL-ish SQL but is deprecated long-term. | Documented; out-of-scope upgrade. |
| R7 | LOW | `springdoc-openapi` produces a different `swagger.json` than the hand-maintained source one. | REQ-068 allows; swagger.json is not consumed by anything inside the app. |
| R8 | LOW | Source `/admin/**` is unauthenticated; new build gates with `ADMIN`. | Deliberate (REQ-080). Tester verifies SC-010. |
| R9 | MEDIUM | Multiple `SecurityFilterChain` beans: REST chain must be `@Order(1)` with `securityMatcher`, else form-login intercepts `/rest/**`. | Spec §7 — explicit ordering; tester (t6) verifies `GET /rest/categories` returns JSON not a redirect. |
| R10 | LOW | Thymeleaf layout dialect version must be Thymeleaf-3-compatible (`3.3.0`). | Pinned in §1. |

---

## 9. Smoke Test (architect's reviewer checklist for t6/t7)

Once t3+t4+t5 produce a buildable `petstore-new/`:

1. `cd petstore-new && ./mvnw -q -DskipTests package` — must succeed; produces `target/petstore-new-1.0.0-SNAPSHOT.jar`.
2. `./mvnw spring-boot:run` (or `java -jar target/petstore-new-*.jar`) — must reach "Started PetstoreApplication" in < 60s (SC-011).
3. `curl -i http://localhost:8080/` — expect `302` redirecting to `/shopping/main`.
4. `curl -i http://localhost:8080/shopping/main` — expect `200` with HTML containing the five category links.
5. `curl -s http://localhost:8080/rest/categories | head` — expect JSON array with seeded Fish/Dogs/Reptiles/Cats/Birds (REQ-123).
6. `curl -u user:user http://localhost:8080/showaccount` — expect `200` (proves `user/user` authenticates with SHA-256 stored hash; SC-005).
7. `curl -u user:user -i http://localhost:8080/admin/category/search` — expect `403` (user lacks `ADMIN`).
8. `curl -u admin:admin -i http://localhost:8080/admin/category/search` — expect `200`.

Any failure here is a CRITICAL blocker (per architect charter "Smoke test" duty).

---

## 10. Handoff Notes

- **t3** (backend bootstrap): create the Maven project per §1, §2; copy + jakarta-rename entities, constraints, `ValidationException`, `ShoppingCartItem`; create repositories per §5; create application.yml per §6; copy `init_db.sql` → `data.sql`. Stop at "schema + seed loads on startup". Do NOT migrate services yet.
- **t4** (backend impl): migrate services (§4.4), REST controllers (§4.5), security (§7), AOP (§3.9), exception handlers (§3.10). Wire `CustomerService` → `PetstoreUserDetailsService`.
- **t5** (frontend): migrate views (§4.9), MVC controllers (§4.8), layouts (§3.4), session cart (§3.3), locale switching. May start in parallel with t4 once t3 is done.
- **t6** (tester): smoke test (§9); integration suite covering SC-001 … SC-011.
- **t7** (reviewer): traceability matrix REQ-001…REQ-123 ↔ implementation + tests.

**Open questions to bubble back to coordinator**: none. All design decisions made.
