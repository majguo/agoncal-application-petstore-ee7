# Backend layer: constructor injection + sliced exception advice

**When**: Porting Java EE (CDI/EJB) service+web stack to Spring Boot.
**Context**: Two parallel error surfaces (REST/JSON and MVC/HTML) sharing one base package.

## Rules (style + architecture)

1. **Constructor injection everywhere except `EntityManager`.** `@Autowired` on fields is banned;
   field injection complicates testing and hides cycles. `EntityManager` is the only exception —
   inject with `@PersistenceContext` because constructor-injecting an EM via Spring is unusual and
   the `@PersistenceContext` lifecycle integration is the conventional path.
2. **`@Service @Transactional @Loggable` triplet** on every service class. `@Loggable` is the
   project's own annotation (replaces the EE `@Interceptors(LoggingInterceptor.class)`); pairing
   it with `@Transactional` mirrors the old `@Stateless` + interceptor combo 1:1.
3. **Two `@ControllerAdvice` slices, never one global.**
   - REST controllers → `@RestControllerAdvice(basePackages = "…web.rest")` → JSON bodies.
   - HTML controllers → `@ControllerAdvice(annotations = Controller.class)` → flash + redirect or
     `ModelAndView("error")`.
   Mixing the two surfaces in a single advice silently breaks content negotiation (JSON clients
   receive HTML error pages or vice versa).
4. **Specification-based predicate ports** for the legacy `AbstractFacade.find(example)` pattern:
   port each field-by-field criteria branch to a `Specification<T>` lambda. Preserves the original
   field set and case-insensitivity rules verbatim — do **not** "improve" by introducing QueryDSL
   or Querydsl-style DSLs unless the project already uses them.
5. **Two `SecurityFilterChain` beans, ordered by `securityMatcher`.** `/rest/**` chain is
   `@Order(1)` with stateless HTTP Basic + CSRF off; HTML chain is `@Order(2)` with form login +
   CSRF on. Putting `/rest/**` second causes the HTML chain to swallow REST requests and apply
   CSRF, which breaks every non-GET REST call.

## Why this matters
Future contributors reading new code should see the same conventions throughout: constructor
injection signals "Spring-style"; the dual-advice pattern signals "this app has both APIs and
HTML". Diverging in any one file forces readers to re-derive the convention from scratch.
