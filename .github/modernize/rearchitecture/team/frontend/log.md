
## [t5] JSF/Facelets → Spring MVC + Thymeleaf migration
- `thymeleaf-layout-dialect` (`layout:decorate` / `layout:fragment`) maps cleanly to legacy `ui:composition` / `ui:define`. One `template.html` + per-section `templateShopping.html` / `templateCRUD.html` mirrored the legacy template inheritance.
- Service method names diverge by entity: `CatalogService` uses `findAllCategories/findProduct/findItems` whereas the per-entity services (`ProductService`, `ItemService`, `CategoryService`, `CountryService`, `CustomerService`, `PurchaseOrderService`) all expose the JPA-style `persist/merge/remove/findById/listAll/page` quartet. Admin CRUD wires to the per-entity services; shopping browse wires to `CatalogService`.
- `ShoppingCartItem.getSubTotal()` (capital T) — easy to mistype as `subtotal`.
- Programmatic auto-login after self-registration: build `UsernamePasswordAuthenticationToken.authenticated(...)`, set the context via the context-holder strategy, then `HttpSessionSecurityContextRepository.saveContext(ctx, request, response)` — without the saveContext call the auth is lost across the redirect.
- `thymeleaf-extras-springsecurity6` provides `sec:authorize="isAuthenticated()"` / `sec:authentication="name"` on the navbar without needing any extra config.
- Address country is FK in a `@Embeddable` `Address` — bind it via a separate `countryId` request param and assign `countryService.findById(id)` in the controller; trying to bind the whole nested object via Thymeleaf is brittle.
- `mvn` needs JDK 21 explicitly: `\C:\Users\jiangma\scoop\apps\microsoft17-jdk\current='C:\Users\jiangma\scoop\apps\microsoft21-jdk\current'`. Default JDK 17 fails with `release version 21 not supported`.
- Learnings consumed: [backend/spring-conventions-services-and-advice, architect/spring-boot-package-layout, architect/preserve-legacy-password-hash]
