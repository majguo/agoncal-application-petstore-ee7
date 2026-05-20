# Source Defects vs Parity-Preservation

Two latent defects in the source must NOT be replicated as-is in a Spring Boot 3 rewrite.

## What Happened
While inventorying `agoncal-application-petstore-ee7` for the SB3+Thymeleaf rewrite (project agoncal-petstore/t1), two security-impacting source-code defects were found and explicitly called out in the spec rather than preserved as parity behavior:
1. `view/shopping/AccountBean.doLogin()` has `// TODO loginContext.login();` commented out. The method only calls `customerService.findCustomer(login)` and treats a non-null return as a successful login — **passwords are never verified** in the running JSF app.
2. `/admin/**` URLs are reachable without authentication. The source's `web.xml` has no `<security-constraint>` and the admin backing beans do no role check. Anyone who knows the URL can CRUD any entity, including `Customer`.

## Takeaway
For any "preserve all observable behavior" inventory task, scan for: (a) commented-out auth calls (`loginContext.login`, `SecurityContext.authenticate`, etc.), (b) missing `<security-constraint>`/`<auth-constraint>` in `web.xml`, (c) admin URL trees without role annotations. Treat these as **deliberate corrections** in the rewrite (call them out with explicit REQ-IDs labeled "improvement") rather than silently preserving them. PM/analyst output should NOT replicate auth bypasses just because they exist in the source.

## Example
- REQ-076: "System MUST verify the supplied password against the stored hashed password on every login attempt. (This is a correction of the source's commented-out `loginContext.login()` …)"
- REQ-080: "Admin URLs (`/admin/**`) MUST require role `ADMIN`. *(This is an improvement over the source, which leaves them unauthenticated …)*"

## History
- 2026-05-20 (agoncal-petstore/t1): initial
