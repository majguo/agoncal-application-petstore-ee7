# Javax → Jakarta JPA Entity Port: Mechanical Recipe

Porting JPA entities from Java EE 7 (`javax.persistence.*`, `javax.validation.*`, `javax.xml.bind.*`) to Spring Boot 3 / Hibernate 6 (`jakarta.*`) is mechanical, but three non-obvious decisions repeat on every entity.

## What Happened
Ported 12 entities from `agoncal-application-petstore-ee7` to `petstore-new/`. Pure import flips would have left three lurking issues: stale JAX-B annotations breaking Jackson, lost serialisation-cycle protection, and missed lifecycle decisions made by the architect.

## Takeaway
For each entity:
1. **Imports**: flip `javax.persistence` → `jakarta.persistence` and `javax.validation` → `jakarta.validation`. Hibernate 6 / Hibernate Validator 8 ships with Spring Boot 3 so no other dependency changes.
2. **`javax.xml.bind.*` annotations**: REST in the rewrite is normally JSON-only (Jackson) — see architect §3.1 type decisions.
   - `@XmlRootElement` → **delete** (Jackson doesn't need it; serialisation works on POJO getters).
   - `@XmlTransient` → **replace with `@JsonIgnore`** — it was almost certainly guarding a `@ManyToOne` back-reference to break a serialisation cycle. Drop it and Jackson stack-overflows on bidirectional relationships.
3. **Lifecycle callbacks**: never port `@PrePersist`/`@PreUpdate` blindly. Cross-check the architect blueprint for any "remove the X callback because security/audit/etc. moves to layer Y" instruction. Petstore's `Customer.@PrePersist digestPassword()` had to be removed — keeping it would double-hash every seed-data password and break login. Reading the architect doc is the only way to catch this; the source code alone gives no hint.
4. **Preserve byte-for-byte**: every `@Column(name="...", length=N, nullable=...)`, every `@NamedQuery`, every `@Table(name="...")`, every `@JoinColumn`/`@JoinTable`. Hibernate parses named queries at startup — one typo and the whole app fails to boot.
5. **Custom constraint annotations**: also pure import-flip. `@Constraint(validatedBy={})` composing built-in constraints (`@Size`, `@NotNull`, `@Pattern`, `@DecimalMin`) keeps working under Hibernate Validator 8 with no further change.

## Example
Source:
```java
import javax.persistence.*;
import javax.xml.bind.annotation.XmlTransient;
...
@ManyToOne(cascade = CascadeType.PERSIST)
@JoinColumn(name = "product_fk", nullable = false)
@XmlTransient
private Product product;
```
Target:
```java
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
...
@ManyToOne(cascade = CascadeType.PERSIST)
@JoinColumn(name = "product_fk", nullable = false)
@JsonIgnore   // preserves cycle-break semantics of legacy @XmlTransient under Jackson
private Product product;
```

## History
- 2026-05-20 (agoncal-petstore/t3): initial — distilled while porting 12 entities for the SB3 + Thymeleaf rewrite.
