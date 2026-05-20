## [t1] Inventoried Petstore EE7 → Spring Boot 3 features
- Source has two latent defects worth highlighting in the spec: (1) `AccountBean.doLogin` has `loginContext.login()` commented out — sign-in only verifies that the login string exists, not the password; (2) `/admin/**` URLs are reachable anonymously. Flagged as REQ-076 and REQ-080 (deliberate corrections, not pure parity).
- The placeholder services `InventoryService`, `ShippingService`, `StatisticService`, the decorator `PurchaseOrderDecorator`, and interface `ComputablePurchaseOrder` are empty no-op classes. Easy mistake to spec these — explicitly excluded.
- Five categories are hard-coded in `main.xhtml`'s image-map AND in `templateShopping.xhtml`'s sidebar: Fish, Dogs, Reptiles, Cats, Birds. Must match seed data exactly.
- `Item.equals` uses `name + description`, not `id`. This matters: adding the "same" item to the cart from two different rows of seed data could collapse them. Preserved in spec.
- `PurchaseOrder.orderLines` is a Set with a join table `t_order_order_line` and equality by `orderDate + customer` — preserve column names.
- Currency: rendered as raw Float + literal `$` in XHTML. Spec leaves room for locale-aware formatter, but keep USD-only.
- The customer password is SHA-256+Base64 (`Customer.digestPassword`). Spec allows the rewrite to upgrade to BCrypt provided seed accounts still authenticate (would require regenerating `init_db.sql` hashes).
- The persistence unit is `drop-and-create` with `init_db.sql` (53 KB) — sample data is non-trivial and should be reloaded via `data.sql` or Flyway.
- Learnings consumed: (none — empty learnings/analyst dir at task start)
