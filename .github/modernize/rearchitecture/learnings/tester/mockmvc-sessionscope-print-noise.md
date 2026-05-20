# MockMvc + session-scoped beans: disable `MockMvcPrint.DEFAULT`

**When:** Writing `@SpringBootTest` + `@AutoConfigureMockMvc` integration tests that
exercise endpoints whose controllers reference a `@SessionScope` (or `@RequestScope`)
bean — e.g. a `ShoppingCart`, `@ConversationScoped` replacement, or any per-user
state bag held in the HTTP session.

**Symptom:** A request that should succeed throws

```
org.springframework.beans.factory.support.ScopeNotActiveException:
  Error creating bean with name 'scopedTarget.shoppingCart':
  Scope 'session' is not active for the current thread; consider defining a
  scoped proxy for this bean if you intend to refer to it from a singleton
Caused by: java.lang.IllegalStateException: No thread-bound request found ...
```

even though the bean is annotated `@SessionScope` (which defaults to
`ScopedProxyMode.TARGET_CLASS`), and even though the test passes a real
`MockHttpSession` via `.session(session)`.

**Why it happens:** The exception is raised **after** the controller has finished
executing. Spring Boot Test auto-configures a `LinesWritingResultHandler`
(`MockMvcPrint.DEFAULT`) that introspects request attributes for the post-test
console dump. By that point the request thread has been unbound from the
session scope, so the scoped proxy's `getTarget()` fails. The actual HTTP
exchange — view resolution, redirect, etc. — already succeeded.

**Fix:** Disable the auto-print on test classes that touch session-scoped beans:

```java
@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@ActiveProfiles("test")
class CartFlowTest { ... }
```

Alternative: keep printing but inspect the cart **inside** the MockMvc request
(e.g. via a custom `ResultMatcher` that reads via the active session).

**Do NOT:** add `RequestContextListener`/`RequestContextFilter`,
re-annotate the production bean with a different proxy mode, or convert it to
`@RequestScope`. The production code is correct; only the test's verbose printer
needs muting.

**Surefire vs Failsafe gotcha for the same use case:** if you name session-flow
tests `*IT.java`, the default Surefire pattern (`*Test`/`*Tests`/`*TestCase`)
will silently skip them. Either name the file `*Test.java` or wire the
`maven-failsafe-plugin` and use `mvn verify`. A renamed file also needs the
**class declaration** renamed — package-private classes compile with mismatched
names but Surefire still matches by the class-file name (which matches the
source filename), so the run will appear empty.
