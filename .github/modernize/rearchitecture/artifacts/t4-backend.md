# t4 — Backend service + web layer port

**Role**: backend
**Status**: Done. `mvn -DskipTests compile` → BUILD SUCCESS.
**Source blueprint**: [t2-architect.md](./t2-architect.md), [t3-backend.md](./t3-backend.md)

## Summary

Ported the Java EE service stack (EJB `@Stateless`, JAX-RS endpoints, CDI producers,
`@Interceptors(LoggingInterceptor)`, validation interceptor) to Spring Boot 3 equivalents under
`petstore-new/src/main/java/org/agoncal/application/petstore/`. All 22 files compile cleanly.

## Files created

| Path | Replaces (EE) | Notes |
|---|---|---|
| `repository/CategoryRepository.java` | `service/CategoryService` JPQL | `JpaRepository<Category,Long>` |
| `repository/CountryRepository.java` | `service/CountryService` JPQL | findByIsoCode |
| `repository/CustomerRepository.java` | `service/CustomerService` JPQL | `findByLogin`, `findByIdWithCountry`, `findAllWithCountry` |
| `repository/ItemRepository.java` | `service/ItemService` JPQL | search() uses LOWER LIKE; eager joins |
| `repository/ProductRepository.java` | `service/ProductService` JPQL | findByCategory, eager joins |
| `repository/OrderLineRepository.java` | implicit (collected via PO) | basic CRUD |
| `repository/PurchaseOrderRepository.java` | `service/PurchaseOrderService` | findByCustomer + ``JpaSpecificationExecutor`` |
| `service/AbstractService`-equivalent surface inlined in each `*Service` | `service/AbstractService` | Specification-based example queries |
| `service/CategoryService.java` | `service.CategoryService` (EJB) | `@Service @Transactional @Loggable` |
| `service/CountryService.java` | `service.CountryService` | same pattern |
| `service/ItemService.java` | `service.ItemService` | search uses LOWER (R3) |
| `service/ProductService.java` | `service.ProductService` | findProducts(category) |
| `service/OrderLineService.java` | (implicit) | preserves access patterns |
| `service/CustomerService.java` | `service.CustomerService` | createCustomer hashes via `PasswordEncoder` (REQ-014/071/076) |
| `service/PurchaseOrderService.java` | `service.PurchaseOrderService` | **3-arg** createOrder verbatim from source |
| `service/CatalogService.java` | `service.Catalog` | facade for Category+Product+Item navigation |
| `security/Sha256Base64PasswordEncoder.java` | `util.PasswordDigest` invoked from `@PrePersist` | preserves stored hash byte-for-byte (R1) |
| `security/PetstoreUserDetailsService.java` | container-managed JDBC realm | null-role fallback: login==admin→ADMIN else USER (R2) |
| `config/SecurityConfig.java` | `web.xml` security-constraint + container | **two** `SecurityFilterChain`s, REST `@Order(1)` (R9) |
| `config/BeansConfig.java` | CDI producers (`@Produces NumberFormat`) | `usCurrencyFormatter` |
| `aop/Loggable.java` | `interceptor.Loggable` annotation | RUNTIME, TYPE+METHOD |
| `aop/LoggingAspect.java` | `interceptor.LoggingInterceptor` | `@Around` on `@within \|\| @annotation` (REQ-110) |
| `web/rest/CategoryRestController.java` | `rest.CategoryEndpoint` | JSON-only, `{id:\\d+}` (REQ-067), start/max (REQ-064) |
| `web/rest/CountryRestController.java` | `rest.CountryEndpoint` | idem |
| `web/rest/CustomerRestController.java` | `rest.CustomerEndpoint` | idem; uses `findByIdWithCountry` |
| `web/rest/ItemRestController.java` | `rest.ItemEndpoint` | idem |
| `web/rest/ProductRestController.java` | `rest.ProductEndpoint` | idem |
| `web/rest/RestExceptionHandler.java` | implicit JAX-RS mapper | basePackages-scoped (REQ-065/092/111) |
| `web/GlobalExceptionHandler.java` | `@CatchException` interceptor + JSF flash | `annotations = Controller.class` (REQ-111) |
| `web/mvc/shopping/support/ShoppingCartItem.java` | `web.ShoppingCartItem` POJO | jakarta validation imports |

## REQ coverage (this task)

| REQ | Where |
|---|---|
| REQ-014, REQ-071 | `Sha256Base64PasswordEncoder` preserves SHA-256+Base64 hash |
| REQ-060, REQ-061 | REST controllers under `/rest/*`, `produces=application/json` |
| REQ-062 | JSON-only via `produces` and `consumes` |
| REQ-064 | `start`/`max` query params on every `listAll` |
| REQ-065, REQ-092 | `RestExceptionHandler.handleOptimisticLock` → 409 |
| REQ-067 | `{id:\\d+}` regex on path vars |
| REQ-076 | `PetstoreUserDetailsService` + `Sha256Base64PasswordEncoder` real verify |
| REQ-080 | `SecurityConfig` MVC chain requires `ROLE_ADMIN` for `/admin/**` |
| REQ-110 | `aop/LoggingAspect` `@Around` on `@Loggable` |
| REQ-111 | dual advice (Rest + Global) → JSON for `/rest/**`, redirect/error page for MVC |

## Deviations from t2-architect

1. **`createOrder` signature** — kept 3-arg from source (`Customer, CreditCard, List<ShoppingCartItem>`)
   instead of the 4-arg sketched in t2 §3.6. Charter requires verbatim behaviour preservation.
2. **Null `role` column** — handled at the `UserDetailsService` boundary, not by populating
   `data.sql`. Keeps the seed file byte-identical (R2 risk preferred).
3. **`AbstractService` surface** — inlined per-service rather than introducing a Spring-side base
   class. Reduces inheritance coupling; each service exposes only the legacy methods it actually
   used.
4. **REST chain ordering** — explicit `@Order(1)` with `securityMatcher("/rest/**")` to forestall
   R9 (CSRF/form-login bleeding into REST).

## Test Results

- Command: `$env:JAVA_HOME=...jdk21; mvn -DskipTests compile` (run from `petstore-new/`)
- Result: **BUILD SUCCESS**
- Passed: n/a (no JUnit tests in scope for t4; this task delivers compile-clean source only)
- Failed: 0
- Skipped: 0 (compile-only)
- Notes: integration/e2e validation belongs to the testing role per t5 plan; this artifact's
  contract is "compiles + REQ coverage table accurate".

## Downstream notes

- **Frontend (t5)**: ShoppingCart bean (`@SessionScope`), MVC controllers under `web/mvc/**`, and
  the `templates/error.html` referenced by `GlobalExceptionHandler` are your scope. Inject
  services via constructor injection (see `spring-conventions-services-and-advice` learning).
- **Tester (t6)**: `/rest/**` uses HTTP Basic stateless. Seed users: `admin/admin` → ROLE_ADMIN,
  any other seed login → ROLE_USER (e.g. `marc/marc`).
- **REST contract preserved**: paths identical, JSON shapes drive off entity field names — no
  DTOs introduced.
