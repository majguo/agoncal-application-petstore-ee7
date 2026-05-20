
## [t6] Build verification + smoke/integration tests for petstore-new
- Build host needs JDK 21 (pom java.version=21) — JDK 17 default rejected with "release version 21 not supported". Used scoop microsoft21-jdk.
- Hit ConversionFailedException from spring.web.locale-resolver: session in application.yml on first context load — Spring Boot's enum only accepts accept_header/fixed; SessionLocaleResolver bean was already in WebMvcConfig, so removed the redundant YAML key.
- Surefire only matches *Test/*Tests (no Failsafe wired); naming files *IT.java silently excluded them. Lesson: until Failsafe is added, integration smoke tests must end in *Test.
- Java requires the public class name = file name; package-private classes survive a rename but Surefire matches by class file name → also rename the class declaration when renaming the file.
- Cart @SessionScope bean fine during MockMvc dispatch, but Spring Boot's MockMvcPrint.DEFAULT accesses session attributes after the request thread is unbound → ScopeNotActiveException. Fix: @AutoConfigureMockMvc(print = MockMvcPrint.NONE) on tests that touch session-scoped beans, or push the assertions into the request thread.
- Static MockMvc helper imports needed: SecurityMockMvcRequestPostProcessors.csrf() / .user() (from spring-security-test) for CSRF-protected POSTs and arbitrary roles; MockHttpSession carries state across mockMvc.perform calls when passed via .session(session).
- Learnings consumed: [backend/spring-data-sql-needs-semicolons, frontend/spring-security-programmatic-login-after-signup]
