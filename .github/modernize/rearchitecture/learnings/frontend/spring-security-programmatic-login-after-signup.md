# Programmatic auto-login after self-registration

**When:** A controller persists a new user and must redirect them into the authenticated
area (e.g. `POST /createaccount` → `redirect:/shopping/main` as a logged-in user).

**How:**
```java
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

private final SecurityContextRepository repo = new HttpSessionSecurityContextRepository();

// 1. capture raw password BEFORE createCustomer() — service hashes it via PasswordEncoder
String rawPassword = customer.getPassword();
Customer persisted = customerService.createCustomer(customer);

// 2. build authenticated token with ROLE_* authorities
var auth = UsernamePasswordAuthenticationToken.authenticated(
        persisted.getLogin(), rawPassword,
        AuthorityUtils.createAuthorityList("ROLE_" + persisted.getRole().name()));

// 3. set context AND save to HTTP session — both steps required
var ctx = SecurityContextHolder.getContextHolderStrategy().createEmptyContext();
ctx.setAuthentication(auth);
SecurityContextHolder.getContextHolderStrategy().setContext(ctx);
repo.saveContext(ctx, request, response);   // <-- this line is the gotcha
```

The controller method must accept `HttpServletRequest request, HttpServletResponse response`
parameters to pass to `saveContext`.

**Gotcha:** Just calling `SecurityContextHolder.setContext(...)` is **not enough** — the
auth is in the thread-local but not persisted to the HTTP session, so the very next request
(after the redirect) shows an anonymous user. `HttpSessionSecurityContextRepository.saveContext`
is the missing piece.

**Don't:** Try to call `AuthenticationManager.authenticate(...)` with the raw password and
the configured `DaoAuthenticationProvider` — works but adds a redundant DB round-trip;
since you just persisted the user with a known role, building the token directly is fine.
