## [t2] Target Spring Boot 3 architecture for petstore-new
- Source has 4 placeholder/empty service classes (`Inventory/Shipping/Statistic/PurchaseOrderDecorator`) — confirmed via t1; dropped from target.
- `Customer.@PrePersist digestPassword()` will double-hash if not removed when copying entity verbatim — flagged as HIGH risk R2.
- H2 `MODE=LEGACY` accepts most MySQL/Derby-flavored DDL, but `init_db.sql` (~53KB) is unverified — t3 must run it early and escalate on failure rather than rewriting silently.
- REST chain ordering with `securityMatcher("/rest/**") @Order(1)` is critical — otherwise form login intercepts `/rest/**` and returns redirects.
- Decided preserve SHA-256+Base64 over BCrypt: changing the algorithm would require regenerating seed hashes in `init_db.sql`, which is out-of-scope for the rewrite.
- Used Thymeleaf layout-dialect (not pure fragments) because source uses `<ui:composition template>` which maps 1:1.
- Learnings consumed: (none)
