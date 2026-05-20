# Spring Boot 3 + Thymeleaf Package Layout Convention

Use `web/mvc` and `web/rest` as sibling subpackages under a single `web/` root to separate HTML controllers from REST controllers cleanly.

## What Happened
On the petstore EE7 → Spring Boot 3 rewrite (t2-architect), there were two distinct controller surfaces: JSF backing beans (rendering Thymeleaf HTML) and JAX-RS endpoints (returning JSON). Naive layouts ("everything in `controller/`" or "controllers under each feature folder") made it hard to apply per-surface Spring Security chains and per-surface exception handlers. Splitting into `web/mvc/{shopping,admin}` and `web/rest/` enabled (a) `securityMatcher("/rest/**")` to find a coherent set of classes, (b) a clean `@ControllerAdvice` for HTML and a `@RestControllerAdvice` for REST, and (c) easy `@Loggable` AOP coverage by package pointcut if ever needed.

## Takeaway
- Default Spring Boot package layout for a mixed-surface app:
  ```
  org.example.app/
  ├── model/        (entities)
  ├── repository/   (Spring Data)
  ├── service/      (@Service @Transactional)
  ├── web/
  │   ├── mvc/      (@Controller — server-side HTML)
  │   └── rest/     (@RestController — JSON API)
  ├── security/     (UserDetailsService, encoder)
  ├── config/       (@Configuration beans)
  ├── aop/          (aspects + their marker annotations)
  ├── validation/constraints/  (custom Jakarta Validation constraints)
  ├── exception/    (custom exceptions)
  └── util/         (helpers)
  ```
- Keep marker annotations next to the aspect that uses them (`aop/Loggable.java` next to `aop/LoggingAspect.java`).
- Custom Jakarta Validation constraints live under `validation/constraints/` so Spring Boot's auto-scan picks them up without explicit registration.

## History
- 2026-05-20 (petstore-rearchitecture/t2): initial
