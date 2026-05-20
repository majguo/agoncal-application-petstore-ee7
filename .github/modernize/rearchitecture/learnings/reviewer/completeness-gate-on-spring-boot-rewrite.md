# Completeness gate for a Java EE → Spring Boot 3 brownfield rewrite

**When:** Running the final `gate-completeness` verdict on a JSF + CDI + EJB + JPA → Spring Boot 3 + Thymeleaf rewrite where the JPA entity model must survive verbatim.

**What to verify (in this order, smallest signal first):**

1. **Re-run the full build yourself.** Don't trust the tester's report alone — re-execute `mvn -B clean verify` and look for `BUILD SUCCESS` plus a `Tests run: N, Failures: 0, Errors: 0, Skipped: 0` summary. On Windows JDK 21 hosts, set `JAVA_HOME` to a JDK matching `pom.xml`'s `java.version`; default `mvn` often picks JDK 17 and fails on `release version 21 not supported`.
2. **Architecture conformance table** — one row per architect decision, one column "where verified in petstore-new/". This is the cheapest way to catch silent drift (e.g. `@PrePersist digestPassword()` left in the entity → double-hash → seed accounts can't log in).
3. **Source-side inventories vs target-side inventories** — list `view/**/*.java`, `**/*.xhtml`, `rest/*.java`, and `@NamedQuery` names from the SOURCE tree, then check each one has a target counterpart or an explicit "intentional drop" justification in the architect spec. This catches dropped backing beans / views / endpoints that no test happened to exercise.
4. **REQ → evidence table** — every REQ-XXX from the spec needs a controller / service / template / test reference. Roll up to {complete | partial | broken} per REQ, then surface counts in the verdict.

**Verdict rule (from `team-charters/teamlead.md` quality bar):** Binary PASS/FAIL only — no "PASS WITH CONDITIONS". HIGH or CRITICAL = FAIL. LOW findings are advisory and never flip the gate.

**Reviewer is read-only.** Even if a one-line fix would close a finding, escalate via `[notify:role]`; don't edit the code under review (otherwise you become a producer and self-audit).

**Artifact shape that works well downstream:** single `t7-reviewer.md` with sections {Verdict, Build/Test Result, Architecture Conformance Table, REQ Coverage Matrix, Gap Scan (JSF/xhtml/JAX-RS/NamedQuery), Findings, Traceability YAML, Final Verdict, Notifications}. The traceability YAML at the end is what the coordinator picks up programmatically.
