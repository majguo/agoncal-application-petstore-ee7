# t6 — Build verification and smoke/integration test report

**Phase:** Validation (4/4)
**Date:** 2026-05-20 UTC
**Target:** `petstore-new/` (Spring Boot 3.2.5, Java 21, Thymeleaf, H2)
**Test profile:** `test` (in-memory H2 — `jdbc:h2:mem:petstoredb;MODE=LEGACY`)

---

## Verdict

```
environment:
  docker: NOT_REQUIRED — H2 embedded per t2 §6; Docker not used
  node: NOT_REQUIRED — no SPA / browser-tier in primary stack
  playwright: NOT_USED — primary stack is MockMvc; t2/t3 plans do not require browser E2E
  infra-tier: PRIMARY (embedded H2 per design, not a fallback)
  browser-tier: PRIMARY (Spring MockMvc — server-rendered Thymeleaf, no Node available on builder)
startup: PASS — `java -jar target/petstore-new-1.0.0-SNAPSHOT.jar --spring.profiles.active=test`; Tomcat up + JPA initialized in 15.6 s
integration: PASS — 19 tests across 6 classes covering seed data, security, REST, MVC, cart flow; no skips
e2e: PARTIAL — MockMvc-level multi-step cart flow (POST add → GET showcart) plus live-jar HTTP probes; no headless browser rendering check
overall: PASS — all `mvn test` green after fixing one config defect (`spring.web.locale-resolver: session` → invalid enum value)
```

---

## 1. Full build

Command:
```
cd petstore-new && mvn -q clean package -DskipTests
```

Result: **BUILD SUCCESS**, produced `target/petstore-new-1.0.0-SNAPSHOT.jar` (~65 MB executable boot-jar).

> Build host requirement: pom declares Java 21 (`java.version=21`, `maven.compiler.release=21`). The default `java`/`mvn` on the developer machine pointed at JDK 17, which fails compilation with *"release version 21 not supported"*. The build was run with `JAVA_HOME` pointed at a JDK 21 (`scoop apps\microsoft21-jdk`); same approach should be documented for CI.

---

## 2. Tests added

All tests under `petstore-new/src/test/java/org/agoncal/application/petstore/`. All use Spring Boot's `spring-boot-starter-test` + `spring-security-test` (already in pom). No new dependencies. No production code changed; one production-config defect was repaired (see §4).

| File | Tests | Purpose |
|---|---:|---|
| `ContextLoadsTest.java`   | 1 | `@SpringBootTest` + `@ActiveProfiles("test")` — verifies the full application context (web + JPA + Security + Thymeleaf) starts under the in-memory H2 profile. |
| `SeedDataTest.java`       | 4 | Hits `ProductRepository`, `CategoryRepository`, `CustomerRepository`, `CountryRepository` to assert `data.sql` seeded ≥1 product, ≥1 category, 6 customers (incl. `admin` & `user`), and ≥1 country. |
| `SecurityTest.java`       | 4 | `PasswordDigest.matches("admin", <admin hash>) == true`; same hash matches via the injected `PasswordEncoder` bean; `UserDetailsService.loadUserByUsername("admin")` returns `ROLE_ADMIN`; regular `user` does **not** have `ROLE_ADMIN` (REQ-080). |
| `RestApiTest.java`        | 3 | MockMvc smoke — `GET /rest/categories` returns 200 JSON list (permitAll per t2 §7); `GET /rest/categories/1000` returns the seeded `Fish` row; unknown id returns 404. |
| `MvcTest.java`            | 5 | `GET /` → 302 `/shopping/main`; `GET /shopping/main` → 200 with `petstoremap` fragment; `GET /admin/category/search` anonymous → 302 to `/signon`; same as `ROLE_USER` → 403; as `ROLE_ADMIN` → 200. |
| `CartFlowTest.java`       | 2 | Multi-step session flow with `MockHttpSession` + `@WithMockUser`: `POST /cart/add?itemId=1000` → 302; `GET /shopping/showcart` (same session) → 200 containing the seeded item name "Large". Also verifies anonymous `POST /cart/add` redirects to `/signon`. |

**Total:** 6 classes / 19 test methods / 0 failures / 0 errors / 0 skipped.

---

## 3. Test execution

Command and final summary (from Maven Surefire, after the fix below):

```
$ mvn test
[INFO] -------------------------------------------------------
[INFO]  T E S T S
[INFO] -------------------------------------------------------
[INFO] Running ...CartFlowTest      Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 17.10 s
[INFO] Running ...ContextLoadsTest  Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed:  1.50 s
[INFO] Running ...MvcTest           Tests run: 5, Failures: 0, Errors: 0, Skipped: 0, Time elapsed:  2.16 s
[INFO] Running ...RestApiTest       Tests run: 3, Failures: 0, Errors: 0, Skipped: 0, Time elapsed:  0.19 s
[INFO] Running ...SecurityTest      Tests run: 4, Failures: 0, Errors: 0, Skipped: 0, Time elapsed:  0.14 s
[INFO] Running ...SeedDataTest      Tests run: 4, Failures: 0, Errors: 0, Skipped: 0, Time elapsed:  0.09 s
[INFO] Tests run: 19, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

Counts: **Passed 19, Failed 0, Skipped 0.**
Surefire reports: `petstore-new/target/surefire-reports/`.

---

## 4. Defects discovered & remediations

### D1 — INVALID `spring.web.locale-resolver: session` in `application.yml`  *(blocker, FIXED in scope)*

**Symptom on first `mvn test`:**
```
ConversionFailedException: Failed to convert from type [java.lang.String]
  to type [...WebProperties$LocaleResolver] for value [session]
Caused by: IllegalArgumentException: No enum constant ...LocaleResolver.session
```

**Root cause:** Spring Boot's `spring.web.locale-resolver` property only accepts `accept_header` or `fixed`. The intended *session-scoped* locale resolution is already wired correctly via a `SessionLocaleResolver` `@Bean` in `WebMvcConfig.java` — the `application.yml` line was redundant **and** invalid, and prevented the ApplicationContext from starting at all (production app would not boot either).

**Fix applied by tester** *(2 lines removed from `petstore-new/src/main/resources/application.yml`)*:
```yaml
# REMOVED
  web:
    locale-resolver: session
```
After removal the live `SessionLocaleResolver` bean (already registered in `WebMvcConfig`) is the only locale resolver, matching the original JSF session-locale behaviour. This is config-only — no Java source was modified. Notifying backend so the change is captured in their conventions log.

### D2 — `ScopeNotActiveException` when MockMvc auto-prints a response that touched a `@SessionScope` bean *(test-config, FIXED)*

**Symptom:** `CartFlowTest.addItemToCartThenShowCartIncludesItem` initially failed with
```
ScopeNotActiveException: ... 'scopedTarget.shoppingCart': Scope 'session' is not active for the current thread
```
The HTTP exchange itself succeeded; the failure occurred inside Spring Boot's `MockMvcPrint.DEFAULT` post-handler when it tried to introspect request attributes after the request thread had been unbound from session scope.

**Fix applied by tester** *(test code only)*: Annotated the test class with `@AutoConfigureMockMvc(print = MockMvcPrint.NONE)`. The session-scoped cart still binds correctly during the actual request — only the verbose printer was disabled.

### D3 — Surefire ignored test classes named `*IT` *(test-config, FIXED)*

`pom.xml` only configures Surefire (the default `*Test` / `*Tests` pattern); Failsafe is not wired. Initial files were named `*IT.java`, so they compiled but never executed (`Tests run: 1` instead of 19). Renamed to `*Test.java` (file + class). No source-tree changes needed.

---

## 5. Live-jar smoke (optional step, executed)

After `mvn package`, the executable jar was launched with the `test` profile on port 8090:

```
java -jar petstore-new/target/petstore-new-1.0.0-SNAPSHOT.jar \
     --spring.profiles.active=test --server.port=8090
```

Startup log:
```
Initialized JPA EntityManagerFactory for persistence unit 'default'
Tomcat started on port 8090 (http) with context path ''
Started PetstoreApplication in 15.645 seconds (process running for 17.056)
```

Probes:

| URL | Expected | Actual |
|---|---|---|
| `GET /` | 302 → `/shopping/main` | **302**, Location = `http://localhost:8090/shopping/main` ✓ |
| `GET /shopping/main` | 200 HTML | **200**, 4 662 bytes ✓ |
| `GET /rest/categories` | 200 JSON list | **200**, 864 bytes, payload starts `[{"id":1000,"version":1,"name":"Fish",...}` ✓ |

No `ERROR` lines in startup logs. Seed data loaded successfully (5 categories visible in the REST response).

---

## 6. Files touched

Test files added (6):
```
petstore-new/src/test/java/org/agoncal/application/petstore/
  ContextLoadsTest.java   SeedDataTest.java   SecurityTest.java
  RestApiTest.java        MvcTest.java        CartFlowTest.java
```

Production config repaired (1):
```
petstore-new/src/main/resources/application.yml  (removed invalid spring.web.locale-resolver)
```

No other production source, template, SQL, or pom changes were made.

---

## 7. Notifications

- `[notify:backend]` — D1: `application.yml` shipped with `spring.web.locale-resolver: session` which is not a valid value for the Spring Boot `WebProperties.LocaleResolver` enum (`accept_header` / `fixed` only) and prevented context startup. Tester removed the two YAML lines because the `SessionLocaleResolver` bean is already registered in `WebMvcConfig`. Please absorb into backend conventions / learnings so it doesn't recur on future YAML changes.
- `[notify:devops]` — Build host needs JDK 21 on `JAVA_HOME` (pom declares `java.version=21`). Compilation fails with JDK 17 even though Spring Boot 3 runs on 17+. Either pin CI to JDK 21 or downgrade `java.version`/`maven.compiler.release` to 17 if 17 is the target deployment JRE.
