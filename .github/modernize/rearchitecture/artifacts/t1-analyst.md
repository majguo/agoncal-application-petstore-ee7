# Feature Specification: YAPS Petstore (Spring Boot 3 + Thymeleaf Rewrite Target)

**Created**: 2026-05-20
**Status**: Draft
**Source application**: `agoncal-application-petstore-ee7` (Java EE 7 — JSF 2.2 + CDI + EJB 3.1 + JPA 2.1 + JAX-RS + JAAS, WildFly target)
**Input**: Inventory all features of this Java EE 7 Petstore application and produce a feature spec with REQ-XXX IDs covering every observable behavior that must be preserved in the Spring Boot 3 + Thymeleaf rewrite.

> This document defines **WHAT** must be preserved (observable behaviors, user flows, endpoint contracts, validation rules, sample data). **HOW** to implement them in Spring Boot 3 / Thymeleaf / Spring Security / Spring Data JPA is owned by the architect/teamlead and downstream roles.

---

## Scope Baseline *(mandatory)*

- **Discovery method**: Recursive enumeration of `src/main/java/**/*.java` (62 Java files), `src/main/webapp/**/*.xhtml` (35 Facelets templates), `src/main/resources/**` (config/i18n/SQL), `src/main/webapp/WEB-INF/{web.xml,faces-config.xml,beans.xml}`, `src/main/resources/META-INF/persistence.xml`. Cross-checked with `project-profile.yaml`.
- **Total items discovered**: 62 Java types + 35 xhtml views + 5 REST endpoints + 8 EJB services + 12 JSF backing beans + 10 JPA entities + 4 custom validation constraints + 2 CDI interceptors + 2 i18n bundles + 1 JAAS LoginModule + 1 SQL seed file (`init_db.sql`, ~53 KB).
- **Items in scope**: **All** observable behaviors of the running web app, REST API, validation rules, security boundaries, i18n, sample data, and persistence schema (JPA entity model preserved verbatim per task brief).
- **Out of scope**:
  - Arquillian test scaffolding (`src/test/java`) — testing strategy is owned by teamlead/tester for the rewrite.
  - WildFly server-specific config (`jboss/datasources/ExampleDS`, `petstore-test.login`) — replaced with embedded Tomcat + Spring DataSource by downstream roles.
  - PrimeFaces theme/CSS pixel-perfect replication — page structure and labels are preserved; styling (Bootstrap or equivalent) is owned by frontend.
  - The placeholder/no-op services `InventoryService`, `ShippingService`, `StatisticService` and CDI decorator `PurchaseOrderDecorator` / interface `ComputablePurchaseOrder` (empty classes in the source). These have no observable behavior and are not preserved.
  - Decorative empty `Discount` / `Vat` qualifier annotations (no implementation in source).

---

## User Scenarios & Testing *(mandatory)*

### User Story 1 — Anonymous shopper browses catalog and searches (Priority: P1)

A visitor lands on the home page, navigates the pet category map / sidebar, drills into products and items, and can run a keyword search — all **without logging in**.

**Why this priority**: This is the public face of the store. If catalog browsing is broken, no customer ever reaches checkout. It also exercises the read-side of every catalog entity (Category → Product → Item).

**Independent Test**: With seed data loaded, hit `/` and verify redirect to the main page; click each of the five hard-coded categories (Fish, Dogs, Reptiles, Cats, Birds); drill from a product to its items to a single item detail; submit a keyword search.

**Acceptance Scenarios**:
1. **Given** the app is freshly started with seed data, **When** the user navigates to `/`, **Then** they are redirected to the main shopping landing page that shows a clickable category image-map / sidebar with the five categories Fish, Dogs, Reptiles, Cats, Birds.
2. **Given** the user clicks category "Dogs", **When** the products page loads, **Then** all products whose category name equals "Dogs" are listed (name + description); if none, the i18n message `product_noProductFound` is shown.
3. **Given** the user clicks a product, **When** the items page loads, **Then** all items for that product are listed with image, name and `unitCost` in dollars; if none, `noItemsFound` is shown.
4. **Given** the user clicks an item, **When** the item detail page loads, **Then** image, unit cost (with `$`), and description are shown; an "Add to Cart" link is rendered **only** if the user is logged in.
5. **Given** the user enters a keyword and submits the search, **When** results render, **Then** items whose `name` or `product.name` (case-insensitive `LIKE %keyword%`) match are listed, ordered by category name then product name; if the keyword is blank, all items are returned.

---

### User Story 2 — Customer registration, login, and account management (Priority: P1)

A visitor creates an account (login + password + password confirmation), then completes their personal/address details, logs in, views their account, updates it, and logs out.

**Why this priority**: Authentication is a hard prerequisite for checkout (Add-to-Cart and order placement are gated by `accountBean.loggedIn`). Sample accounts `user/user` and `admin/admin` ship with the seed data.

**Independent Test**: From sign-on page, create a new account, complete personal info, log in, view account, update one field, log out, log back in.

**Acceptance Scenarios**:
1. **Given** the sign-on page is shown, **When** the user submits a returning-customer login with blank `login`, **Then** the warning `id_filled` is displayed and no authentication is attempted.
2. **Given** the user submits a returning-customer login with blank password, **Then** the warning `pwd_filled` is displayed.
3. **Given** the user submits a sign-up form where the login already exists, **Then** the warning `login_exists` is shown and the customer is not created.
4. **Given** the sign-up form is submitted with empty login/password/confirmation OR password ≠ confirmation, **Then** warnings `id_pwd_filled` or `both_pwd_same` are shown respectively.
5. **Given** a valid sign-up, **When** the user proceeds to the create-account form and submits valid personal info + address, **Then** the customer is persisted (password hashed) and the user is taken to the main page in a logged-in state.
6. **Given** a logged-in user clicks "Edit Your Account Information", **When** they submit changes, **Then** the customer is updated and the info message `account_updated` is shown.
7. **Given** a logged-in user clicks logout, **Then** the session/conversation is ended, `loggedinCustomer` is cleared, the info message `been_loggedout` is shown, and the user lands on the main page.
8. **Given** a user logs in with valid credentials matching a stored customer, **Then** they are redirected to the main page; subsequent `Add-to-Cart` links become active.

---

### User Story 3 — Logged-in customer places an order (Priority: P1)

A logged-in customer adds items to their cart, adjusts quantities, removes items, sees a running total, proceeds to confirm-order (review delivery address + enter credit card), and confirms the purchase.

**Why this priority**: This is the core revenue path. Cart state must survive across catalog navigation within the same browser session (conversation scope in EE; equivalent session/cart scope in the rewrite).

**Independent Test**: Log in, add two different items, add one of them again (quantity becomes 2), remove one, proceed to checkout, confirm order with valid credit card data; verify the persisted order has correct order-lines.

**Acceptance Scenarios**:
1. **Given** the cart is empty, **When** the user clicks "Add to Cart" for an item, **Then** the cart contains one line with that item and quantity 1; if the same item is added again the existing line's quantity is incremented (not a duplicate line).
2. **Given** the cart has lines, **When** the user clicks "Remove" on a line, **Then** that line is removed; total recalculates.
3. **Given** the cart has lines, **When** the cart page renders, **Then** each row shows `product.name`, `item.name`, an editable quantity, `unitCost`, sub-total (`unitCost × quantity`) in dollars, and a cart total equal to the sum of sub-totals.
4. **Given** the cart is non-empty, **When** the user clicks "Check Out", **Then** the confirm-order page renders pre-populated with the customer's first name, last name, email (read-only) and editable delivery address (street1, street2, city, state, zipcode, country select).
5. **Given** the confirm-order form is submitted with valid Credit Card number, type (enum), and expiry "MM/YY", **Then** a `PurchaseOrder` is persisted with `orderDate = today`, the customer, the credit card, the delivery address, and one `OrderLine` per cart line (quantity + item) — the cart is cleared and the conversation ends; the user lands on an order-confirmed page that displays the new order id and the configured "thank you" / "you will receive an email" copy.
6. **Given** confirm-order is invoked with an empty cart, **Then** a `ValidationException("Shopping cart is empty")` is raised and surfaced as an error message; no order is persisted.

---

### User Story 4 — Administrator CRUD over reference and transactional data (Priority: P2)

An administrator (or any user reaching the admin URLs) can list/search/view/create/update/delete the six core entities through the admin web UI.

**Why this priority**: The shop is unusable long-term without admin maintenance, but day-one shoppers don't see it. **Note: the source application does *not* enforce a role check on `/admin/**` URLs — admin pages are reachable without authentication. This is recorded faithfully as a known behavior**; see REQ-080 below for the rewrite's security baseline.

**Independent Test**: For each of the six entities (Category, Country, Customer, Item, Product, PurchaseOrder), exercise the search page (with at least one filter field), the view page, the create page, an update, and a delete.

**Acceptance Scenarios**:
1. **Given** the admin Category search page (`/admin/category/search`), **When** the user enters a partial name and submits, **Then** matching categories are listed using case-insensitive `LIKE %name%` (and `description` if provided), paginated 10 per page.
2. **Given** the admin Category create page, **When** valid name + description are submitted, **Then** the entity is persisted and the user is redirected to the search page.
3. **Given** the admin Category view page for an id, **When** "Update" is submitted with changes, **Then** the entity is merged; "Delete" removes it and redirects to search.
4. **Given** the admin Country / Customer / Item / Product / PurchaseOrder search pages, **Then** they each provide example-based filtering analogous to Category, using the example fields declared in their respective service `getSearchPredicates` (Customer: firstName/lastName/telephone/email/login; PurchaseOrder: delivery address fields street1/street2/city/state/zipcode).
5. **Given** a paginated admin list, **Then** page size is **10** and the paginator template (`paginator.xhtml` equivalent in the rewrite) shows page navigation.

---

### User Story 5 — Programmatic CRUD via REST API (Priority: P2)

A REST client can perform full CRUD on Categories, Countries, Customers, Items, and Products under the `/rest` base path, exchanging JSON or XML.

**Why this priority**: External integrations and the swagger.json shipped with the source rely on these endpoints. They are independent of the JSF UI and can be tested with curl/Postman.

**Independent Test**: For each of the five resources, exercise POST (create) → GET by id → GET list (with optional `start`/`max` pagination) → PUT (update) → DELETE.

**Acceptance Scenarios**:
1. **Given** `POST /rest/categories` with a valid JSON body, **When** the request completes, **Then** the server returns `201 Created` with a `Location` header pointing to `/rest/categories/{id}` and the entity is persisted.
2. **Given** `GET /rest/categories/{id}` for an existing id, **Then** `200 OK` with the entity body (JSON or XML per `Accept`); for a missing id, `404 Not Found`.
3. **Given** `GET /rest/categories?start=10&max=20`, **Then** items 11–30 (zero-based offset, ordered by `id`) are returned; both query params are optional.
4. **Given** `PUT /rest/categories/{id}` with a body whose `version` is stale, **Then** the server returns `409 Conflict` (JPA `OptimisticLockException` ⇒ HTTP 409).
5. **Given** `DELETE /rest/categories/{id}` for an existing id, **Then** `204 No Content`; for a missing id, `404 Not Found`.
6. **Given** the same five operations against `/rest/countries`, `/rest/customers`, `/rest/items`, `/rest/products`, **Then** identical semantics apply. The `customers` and `products` list/find queries eagerly fetch `homeAddress.country` and `category` respectively.
7. **Given** the application base path, **Then** the REST API is rooted at `/rest` (preserve `@ApplicationPath("/rest")` equivalent).

---

### User Story 6 — Internationalization (Priority: P3)

UI labels and messages are externalized in resource bundles `Messages.properties` (English, default) and `messages_fr.properties` (French). Validation messages are in `ValidationMessages[_fr].properties`.

**Why this priority**: A bilingual UI is a documented feature but does not block core flows.

**Independent Test**: Switch locale to French via `LocaleBean.setLanguage("fr")` (or equivalent in the rewrite) and verify a sample of labels (e.g., `signon_signIn`, `shoppingCart_empty`) render in French.

**Acceptance Scenarios**:
1. **Given** the default locale is English, **Then** all labels referenced by templates resolve from `Messages.properties`.
2. **Given** the user switches to French, **Then** the same labels resolve from `messages_fr.properties`; missing keys fall back to English (or the key itself).
3. **Given** a Bean Validation violation, **Then** the message is sourced from `ValidationMessages[_fr].properties` (e.g., `org.agoncal.application.petstore.constraints.Login.message`).

---

### Edge Cases

- **Empty cart at checkout**: confirm-order with empty cart raises a validation error, no `PurchaseOrder` row is inserted.
- **Duplicate item add**: adding an already-present item increases the quantity of the existing cart line; it does **not** create a duplicate line (equality based on `Item.name + description`).
- **Login length boundary**: login must be 1–10 chars (`@Login` constraint). 11-char logins must be rejected at validation time.
- **Customer date-of-birth**: must be `@Past` (strictly before today).
- **Address required fields**: `street1` (5–50), `city` (2–50), `zipcode` (1–10), `country` are required; `street2` and `state` are optional.
- **Country code constraints**: `isoCode` exactly 2 chars; `iso3` and `numcode` exactly 3 chars; `name` and `printableName` 2–80 chars.
- **Image path required for Item**: `@NotEmpty` (custom constraint — non-null, non-blank).
- **Item unit cost positive**: `@Price` custom constraint (treat as "non-null, positive amount" — preserve semantics).
- **Optimistic locking**: every entity has `@Version`; concurrent edits via REST `PUT` return HTTP `409 Conflict`.
- **Search with blank/null keyword**: returns all items (uppercase `LIKE '%%'`).
- **REST 404 vs body**: DELETE/GET-by-id for missing id returns `404 Not Found` with empty body; PUT does not 404 on missing id (it merges).
- **Sample seed data**: shipped `init_db.sql` (~53 KB) must populate categories, products, items, countries, plus the `user/user` and `admin/admin` customers; persistence unit is configured `drop-and-create` then load the SQL on startup.
- **Persistence behavior on customer create**: the country sub-entity is re-fetched from the DB and re-attached to the customer's `homeAddress` before persist; the same pattern applies when creating a `PurchaseOrder` (delivery address country re-attached, customer/items merged).
- **Customer password storage**: `Customer.@PrePersist` digests the plain-text password with `SHA-256` and Base64-encodes it; the source's `digestPassword` is the canonical hashing function (preserve at minimum the ability to verify a customer who logs in with the original plaintext — the rewrite MAY upgrade to a stronger algorithm provided seed accounts `user/user` and `admin/admin` still authenticate).
- **Logging interceptor**: every service/endpoint annotated `@Loggable` emits an entering/exiting log around each business-method call.
- **Exception interceptor (JSF only)**: any uncaught exception inside a backing-bean method annotated `@CatchException` is logged and surfaced as a `FacesMessage` (no white page). Rewrite must provide an equivalent user-friendly error surface.
- **Customer login behavior in source**: the JSF `AccountBean.doLogin` currently has the JAAS `loginContext.login()` call commented out and only resolves the customer by `login` (no password check). The rewrite **MUST** restore real password verification — this is captured as REQ-076 below.
- **Admin URLs are unauthenticated in source**: `/admin/**` URLs are reachable without a session. The rewrite SHOULD gate them behind the `ADMIN` role (REQ-080) — flagged as a deliberate security improvement.

---

## Requirements *(mandatory)*

> Every REQ below is a behavior that must be preserved (or, where explicitly marked "improvement", deliberately corrected) in the Spring Boot 3 + Thymeleaf rewrite. The JPA entity model is preserved verbatim (entity classes, field names, column names, named queries, validation constraints).

### Functional Requirements — Catalog (Public Shopping)

- **REQ-001**: System MUST serve a public landing page at `GET /` that redirects to the main shopping page (source uses `index.html` → `/shopping/main.xhtml`).
- **REQ-002**: The main page MUST present the five categories **Fish, Dogs, Reptiles, Cats, Birds** as navigation links (the image-map of the source may be rendered as plain links in the rewrite; the five category names are part of the seed data and must continue to exist).
- **REQ-003**: System MUST list products by category name; selecting a category renders all `Product` rows where `product.category.name = :name`.
- **REQ-004**: System MUST list items by product id; selecting a product renders all `Item` rows where `item.product.id = :productId` with image, name, unit cost.
- **REQ-005**: System MUST display a single item detail page showing image, unit cost (in dollars), and description.
- **REQ-006**: System MUST support full-text-ish item search by keyword: case-insensitive substring match against `item.name` OR `item.product.name`, ordered by category name then product name; blank keyword returns all items.
- **REQ-007**: When a list is empty, system MUST display the appropriate "no products found" / "no items found" i18n message rather than an empty table.
- **REQ-008**: Catalog browsing MUST be available to anonymous (not-logged-in) users; "Add to Cart" links MUST be rendered only when a customer is logged in.

### Functional Requirements — Customer Account

- **REQ-010**: Users MUST be able to register a new customer via a two-step flow: (1) choose login + password + confirm password on the sign-on page; (2) complete personal info (first name, last name, email, telephone, date-of-birth) + home address (street1, street2, city, state, zipcode, country) on the create-account page.
- **REQ-011**: System MUST reject sign-up when the login already exists (warning `login_exists`).
- **REQ-012**: System MUST reject sign-up when login, password, or confirmation is blank (warning `id_pwd_filled`).
- **REQ-013**: System MUST reject sign-up when password ≠ confirmation (warning `both_pwd_same`).
- **REQ-014**: System MUST hash the password before persisting; verifying a sign-in MUST succeed against the original plaintext provided at registration.
- **REQ-015**: Users MUST be able to log in with login + password and be redirected to the main page on success.
- **REQ-016**: Users MUST be able to log out, which clears the logged-in customer, ends any active conversation/cart scope, and shows the `been_loggedout` info message.
- **REQ-017**: Logged-in users MUST be able to view their account (read-only) on a "show account" page that shows login, first name, last name, email, telephone, date of birth, computed **age**, and full home address.
- **REQ-018**: Logged-in users MUST be able to update their account (every field except `login`) and see the `account_updated` info message on success.
- **REQ-019**: Age MUST be computed from `dateOfBirth` (the JPA `@PostLoad/@PostPersist/@PostUpdate` callback in `Customer` computes it; equivalent computation in the rewrite is acceptable — e.g., a transient getter).
- **REQ-020**: Customer `login` MUST be subject to the `@Login` constraint: `@NotNull`, length 1–10.
- **REQ-021**: Customer `email` MUST be validated by the custom `@Email` constraint (preserve the source's behavior: nullable email that, when present, conforms to a standard email regex).
- **REQ-022**: Customer `firstName` and `lastName` MUST be 2–50 chars and not null.
- **REQ-023**: Customer `dateOfBirth` MUST be `@Past` when supplied.
- **REQ-024**: System MUST seed two sample customers via `init_db.sql`: `user/user` (USER role) and `admin/admin` (ADMIN role).

### Functional Requirements — Shopping Cart & Checkout

- **REQ-030**: System MUST maintain a per-user shopping cart that persists across catalog page navigations within the same browser session.
- **REQ-031**: "Add to Cart" MUST add a new cart line with quantity 1 if the item is not already in the cart, OR increment the quantity of the existing line if it is.
- **REQ-032**: "Remove" on a cart line MUST delete that line from the cart.
- **REQ-033**: The cart page MUST show, per line: `product.name`, `item.name`, editable quantity, unit cost ($), sub-total (`unitCost × quantity`), and a remove link; an overall cart total = sum of sub-totals.
- **REQ-034**: When the cart is empty, the cart page MUST show the i18n message `shoppingCart_empty` and hide the data table.
- **REQ-035**: "Check Out" MUST navigate to a confirm-order page pre-populated with the logged-in customer's read-only first name / last name / email and editable delivery address (street1, street2, city, state, zipcode, country select).
- **REQ-036**: The confirm-order page MUST collect credit card number, credit card type (enum, with values from `CreditCardType`), and expiry date in `MM/YY` format.
- **REQ-037**: Submitting confirm-order MUST persist a new `PurchaseOrder` with `orderDate = today`, the customer (merged), the entered credit card (embedded), the delivery address (with the country re-fetched and re-attached), and one `OrderLine` per cart line (quantity + item merged). The cart MUST be cleared and the conversation/cart scope ended.
- **REQ-038**: After confirmation, the user MUST land on an order-confirmed page that displays the new order id and the localized "thank you" / "you will receive an email" copy (no email is actually sent — preserve the source's copy-only behavior; do NOT add email sending).
- **REQ-039**: Submitting confirm-order with an empty cart MUST raise a validation error ("Shopping cart is empty") and NOT persist any order.
- **REQ-040**: `OrderLine.quantity` MUST be at least 1 (`@Min(1)`).

### Functional Requirements — Admin CRUD (Web UI)

- **REQ-050**: System MUST provide admin pages under `/admin/{entity}/(search|create|view)` for each of: `category`, `country`, `customer`, `item`, `product`, `purchaseOrder` — preserving the source URL structure (Thymeleaf views replace `.xhtml`).
- **REQ-051**: Each admin **search** page MUST support example-based filtering using the fields exposed by the source's `getSearchPredicates`:
  - Category: name, description
  - Country: (no per-field filters in source — list-all)
  - Customer: firstName, lastName, telephone, email, login (all case-insensitive `LIKE %v%`)
  - Item: (list-all in source admin bean — preserve)
  - Product: (list-all in source admin bean — preserve)
  - PurchaseOrder: street1, street2, city, state, zipcode (delivery address fields, case-insensitive `LIKE %v%`)
- **REQ-052**: Admin search results MUST be paginated with page size 10 and previous/next navigation.
- **REQ-053**: Admin **create** MUST persist a new entity and redirect to its search page on success.
- **REQ-054**: Admin **view** MUST display the entity and support **Update** (merge) and **Delete** (remove) actions; Update redirects to view, Delete redirects to search.
- **REQ-055**: Selecting referenced entities (e.g., Product's Category, Item's Product, Customer's home Country) MUST be done via dropdowns populated by the corresponding "list all" method.
- **REQ-056**: All admin updates MUST honor JPA optimistic locking (`@Version`); concurrent edits MUST surface a clear error.

### Functional Requirements — REST API

- **REQ-060**: System MUST expose a REST API under base path `/rest`.
- **REQ-061**: System MUST expose `/rest/categories`, `/rest/countries`, `/rest/customers`, `/rest/items`, `/rest/products` — each supporting the full CRUD set below.
- **REQ-062**: `POST /rest/{resource}` with body MUST persist a new entity and return `201 Created` with `Location: /rest/{resource}/{id}`. Body MUST be accepted as JSON. (The source also accepts `application/xml` — XML support is OPTIONAL in the rewrite; JSON is mandatory.)
- **REQ-063**: `GET /rest/{resource}/{id}` MUST return `200 OK` with the entity for an existing id and `404 Not Found` for a missing id.
- **REQ-064**: `GET /rest/{resource}` MUST return a list with optional `start` (zero-based offset) and `max` (page size) query parameters; ordering is by `id` ascending.
  - For `/rest/customers`, the query MUST eagerly fetch `homeAddress.country`.
  - For `/rest/products`, the query MUST eagerly fetch `category`.
  - For `/rest/items`, the query MUST eagerly fetch `product`.
- **REQ-065**: `PUT /rest/{resource}/{id}` MUST merge the supplied entity and return `204 No Content`; a stale `@Version` MUST return `409 Conflict`.
- **REQ-066**: `DELETE /rest/{resource}/{id}` MUST remove the entity and return `204 No Content`, or `404 Not Found` if the id does not exist.
- **REQ-067**: Path parameters MUST match `[0-9]+` (numeric only); other shapes MUST result in `404` (preserve `{id:[0-9][0-9]*}` regex semantics).
- **REQ-068**: The REST API MUST be discoverable via an OpenAPI/Swagger description (the source ships `swagger.json`; the rewrite SHOULD use springdoc-openapi or equivalent — exact tool is the architect's call).

### Functional Requirements — Security & Authentication

- **REQ-070**: System MUST authenticate customers using login + password against the `Customer` table (the source's JAAS `SimpleLoginModule` calls `CustomerService.findCustomer(login, password)` — the rewrite uses Spring Security with a `UserDetailsService` backed by the same `Customer` entity).
- **REQ-071**: Passwords MUST NOT be stored in plaintext at rest. (Source uses SHA-256 + Base64 via `Customer.digestPassword`. The rewrite MAY upgrade to BCrypt or another modern algorithm provided the two seed accounts `user/user` and `admin/admin` continue to authenticate after data is reloaded; if the rewrite changes the algorithm, the `init_db.sql` seed hashes MUST be regenerated accordingly.)
- **REQ-072**: System MUST support two roles, `USER` and `ADMIN`, as defined by `UserRole`; the seed customer `admin/admin` MUST have role `ADMIN`, `user/user` MUST have role `USER`.
- **REQ-073**: Authenticated users MUST be able to log out, ending the session and any cart-scoped state.
- **REQ-074**: Anonymous users MUST be able to browse the catalog (all `/shopping/*` URLs except those that require a cart/customer).
- **REQ-075**: Anonymous users MUST be blocked from "Add to Cart" and checkout (the UI hides the link; the controller MUST also reject the action server-side).
- **REQ-076**: System MUST verify the supplied password against the stored hashed password on every login attempt. (This is a **correction** of the source's commented-out `loginContext.login()` — the rewrite MUST NOT log a user in solely on a matching login string.)
- **REQ-077**: Failed login (unknown login or wrong password) MUST surface a generic localized error and MUST NOT disclose whether the login exists.
- **REQ-078**: Session timeout MUST default to 30 minutes idle (matches source `web.xml` `<session-timeout>30</session-timeout>`).
- **REQ-079**: CSRF protection MUST be enabled for state-changing POST/PUT/DELETE submitted from browser forms (Thymeleaf forms; default Spring Security behavior). The REST API MAY be exempted from CSRF when authenticated via a stateless mechanism — at minimum, document the choice in the architect's design.
- **REQ-080**: Admin URLs (`/admin/**`) MUST require role `ADMIN`. *(This is an **improvement** over the source, which leaves them unauthenticated; flagged here because it changes observable behavior and must be acknowledged.)*

### Functional Requirements — Validation & Data Integrity

- **REQ-090**: System MUST enforce Bean Validation (Jakarta Validation) on all entity fields with annotations preserved from the source: `@NotNull`, `@Size`, `@Past`, `@Min`, and the custom `@Email`, `@Login`, `@NotEmpty`, `@Price`.
- **REQ-091**: Validation errors on JSF forms must be surfaced inline next to the offending field (source uses `<h:message for="…"/>`); the rewrite MUST surface field-level errors next to the field in Thymeleaf forms.
- **REQ-092**: All entities MUST carry `@Version` and updates MUST honor optimistic locking.
- **REQ-093**: `Address` is an `@Embeddable` on both `Customer.homeAddress` and `PurchaseOrder.deliveryAddress`; both MUST be `@Valid` cascaded.
- **REQ-094**: `CreditCard` is an `@Embeddable` on `PurchaseOrder.creditCard`; required fields (`creditCardNumber`, `creditCardType`, `creditCardExpDate`) MUST be enforced.
- **REQ-095**: `Customer.equals/hashCode` is by `login`; `Item` and `Product` by `name + description`; `Country` by `isoCode`; `Address` by `street1 + city + zipcode`; `PurchaseOrder` by `orderDate + customer`. These equality semantics MUST be preserved (they affect Set-based collections such as `PurchaseOrder.orderLines`).

### Functional Requirements — Persistence

- **REQ-100**: The rewrite MUST preserve the JPA entity model: classes `Address` (embeddable), `Category`, `Country`, `CreditCard` (embeddable), `CreditCardType` (enum), `Customer`, `Item`, `OrderLine`, `Product`, `PurchaseOrder`, `UserRole` (enum) — including field names, column names (`first_name`, `last_name`, `credit_card_number`, `zip_code`, `iso_code`, `order_date`, `product_fk`, `category_fk`, `customer_fk`, `order_fk`, `order_line_fk`, `item_fk`, `vat_rate`, `discount_rate`, etc.), named queries (`Customer.findByLogin`, `Customer.findByLoginAndPassword`, `Customer.findAll`, `Customer.findByEmail`, `Customer.findByUUID`, `Category.findByName`, `Category.findAll`, `Product.findByCategoryName`, `Product.findAll`, `Item.findByProductId`, `Item.search`, `Item.findAll`, `Order.findAll`), table names (`purchase_order`, `order_line`, `t_order_order_line` join table with `order_fk`/`order_line_fk`).
- **REQ-101**: The rewrite MUST allow a fresh start-up to recreate the schema and load the sample data from `init_db.sql` (the source uses `javax.persistence.schema-generation.database.action=drop-and-create` + `sql-load-script-source=init_db.sql`). Equivalent behavior is acceptable (Hibernate `ddl-auto=create-drop` + `data.sql` or Flyway/Liquibase with the same data).
- **REQ-102**: Tx semantics: each service method participates in a managed transaction (source uses EJB CMT via `@Stateless`); the rewrite MUST run service methods inside a Spring-managed transaction.

### Functional Requirements — Cross-cutting

- **REQ-110**: All service / REST methods annotated `@Loggable` in the source MUST emit entering/exiting log entries in the rewrite (e.g., via a Spring AOP aspect or `@Slf4j` interceptor). The exact format may change but the coverage (every business method on every service/endpoint) MUST be preserved.
- **REQ-111**: Uncaught exceptions in web controllers MUST be surfaced as user-friendly localized error messages, not stack traces (source uses `@CatchException` interceptor on JSF backing beans; the rewrite uses `@ControllerAdvice` / `@ExceptionHandler`).
- **REQ-112**: System MUST support at least English (default) and French via resource bundles. Bundle base name is `Messages` (UI) and `ValidationMessages` (validation). Users MUST be able to switch language at runtime via a session-scoped locale (source uses `LocaleBean`; rewrite uses `LocaleResolver` + `LocaleChangeInterceptor` or equivalent).
- **REQ-113**: System MUST display monetary values in dollars (`$`) using the source's current display format (raw `Float` rendered with the JSF/PrimeFaces default; the rewrite SHOULD use a locale-aware currency formatter — preserving "USD" as the only currency).
- **REQ-114**: Dates of birth on the account creation form MUST be selectable via a date-picker (source uses PrimeFaces `<p:calendar>` with pattern `d/M/yyyy`; the rewrite uses any HTML5 date input or Thymeleaf-friendly picker).
- **REQ-115**: System MUST render images for items from the path stored in `Item.imagePath`, served under a static `/images/{imagePath}` route (source serves them from `src/main/webapp/resources/images/`).

### Functional Requirements — Deployment / Operability

- **REQ-120**: Application MUST start as a single Spring Boot 3 executable (embedded Tomcat). Source artifact is a WAR for WildFly; the rewrite is a JAR with embedded servlet container.
- **REQ-121**: All generated code MUST live under a new top-level folder `petstore-new/` per the user's brief. The source tree under `src/` MUST be left intact.
- **REQ-122**: Build MUST be Maven-based with `org.springframework.boot:spring-boot-starter-parent` 3.x and Java 17+ (or whatever the architect selects within Spring Boot 3 compatibility).
- **REQ-123**: At startup, a working application MUST: serve `/` → main page; serve `/admin/category/search` (gated by ADMIN per REQ-080); serve `GET /rest/categories` returning the seeded categories; allow `user/user` and `admin/admin` to log in.

---

### Key Entities *(preserved from source — JPA model is canonical)*

- **Category** — a top-level grouping of products (e.g., Fish, Dogs). Fields: id, version, name (1–30, unique-ish — enforced only by app code, not a DB constraint in source), description (≤3000).
- **Product** — a kind of pet within a category (e.g., "Bulldog"). Fields: id, version, name, description, category (ManyToOne, cascade PERSIST).
- **Item** — a buyable SKU of a product (e.g., "Female Adult Bulldog"). Fields: id, version, name, description, imagePath (required), unitCost (`@Price`), product (ManyToOne).
- **Customer** — a registered user. Fields: id, version, firstName, lastName, telephone, email, login (1–10, unique), password (hashed), uuid (optional), role (USER/ADMIN), dateOfBirth (`@Past`), age (transient, derived), homeAddress (embedded, valid).
- **Address** — embeddable. Fields: street1 (5–50), street2 (optional), city (2–50), state (optional), zipcode (1–10), country (ManyToOne cascade PERSIST).
- **Country** — fields: id, version, isoCode (2), name (2–80), printableName (2–80), iso3 (3), numcode (3).
- **CreditCard** — embeddable. Fields: creditCardNumber (1–30), creditCardType (enum), creditCardExpDate (1–5, "MM/YY").
- **CreditCardType** — enum (values defined by source; preserved verbatim).
- **UserRole** — enum: USER, ADMIN.
- **PurchaseOrder** (table `purchase_order`) — fields: id, version, orderDate (set on `@PrePersist`), totalWithoutVat, vatRate, vat, totalWithVat, discountRate, discount, total, customer (ManyToOne), orderLines (OneToMany via join table `t_order_order_line`, cascade ALL, eager), deliveryAddress (embedded), creditCard (embedded).
- **OrderLine** (table `order_line`) — fields: id, version, quantity (`@Min(1)`), item (ManyToOne).

---

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: All five public catalog flows (home → category → product → item; search) succeed end-to-end with seed data, with response times under 1 second on a developer laptop.
- **SC-002**: A new visitor can register, log in, browse, add 3 items to cart, check out, and see the order confirmation in under 3 minutes of interaction time.
- **SC-003**: 100% of the 30+ REQ-XXX requirements above have at least one corresponding integration or e2e test in the rewrite's test suite (target owned by tester/teamlead).
- **SC-004**: All five REST resources pass an automated CRUD suite (POST → GET id → GET list → PUT → DELETE) returning the documented status codes (`201`, `200`, `204`, `404`, `409`) — 25 assertions minimum.
- **SC-005**: Both seed accounts (`user/user`, `admin/admin`) authenticate successfully on a clean startup of the rewrite.
- **SC-006**: Switching the UI language between English and French changes at least 10 sampled labels on the sign-on and shopping-cart pages.
- **SC-007**: Optimistic-locking conflict on a REST `PUT` returns HTTP 409 (verifiable by issuing two PUTs against the same `id` with the same stale `version`).
- **SC-008**: Bean Validation rejects a customer registration with login length 11 (boundary +1) and accepts login length 10.
- **SC-009**: Empty cart at checkout fails with a validation message and persists 0 new rows to `purchase_order` / `order_line`.
- **SC-010**: Anonymous users receive a 401/redirect when attempting `/admin/**` or any state-changing shopping endpoint requiring authentication.
- **SC-011**: A fresh `mvn spring-boot:run` (or `./mvnw`) inside `petstore-new/` brings the app up to a healthy state with the seeded schema in under 60 seconds on a developer laptop.

---

## Assumptions

- The brief says "Preserve the JPA entity model" — interpreted as: keep entity classes, field names, column names, table names, named queries, and validation annotations. Minor unavoidable adjustments (e.g., `javax.persistence.*` → `jakarta.persistence.*` for Jakarta EE 9+ on Spring Boot 3, `javax.validation.*` → `jakarta.validation.*`) are mandatory and not considered a violation.
- The brief says "Output all generated code into a new folder named `petstore-new`" — interpreted as: create `petstore-new/` at the repo root; do not modify the source tree under `src/`.
- The source's commented-out password verification (`// TODO loginContext.login();` in `AccountBean`) is treated as a defect; the rewrite MUST verify the password (REQ-076).
- The source's unauthenticated `/admin/**` URLs are treated as a security gap; the rewrite gates them behind role `ADMIN` (REQ-080). This is the only deliberate behavior change.
- `application/xml` content negotiation on the REST API is treated as optional (JSON-only is acceptable in the rewrite).
- The placeholder `Inventory/Shipping/Statistic/PurchaseOrderDecorator/ComputablePurchaseOrder` types are excluded from the rewrite scope (no observable behavior).
- The Swagger annotations (`io.swagger.annotations.*`) on the JAX-RS endpoints in the source become `springdoc-openapi` annotations or are dropped in favor of springdoc's automatic scanning — implementation choice belongs to the architect.

---

# Requirements Quality Checklist

## Requirement ID Coverage
- [x] All requirements use REQ-XXX format
- [x] IDs are unique and grouped by domain (001+ catalog, 010+ account, 030+ cart, 050+ admin, 060+ REST, 070+ security, 090+ validation, 100+ persistence, 110+ cross-cutting, 120+ deployment)

## Testability
- [x] Every requirement is independently testable
- [x] Acceptance criteria are concrete (Given-When-Then)

## Completeness
- [x] Scope Baseline section complete (discovery method documented)
- [x] User Scenarios prioritized (P1 catalog/account/order, P2 admin/REST, P3 i18n)
- [x] Functional requirements cover all in-scope items (catalog, account, cart, admin, REST, security, validation, persistence, cross-cutting, deployment)
- [x] Success criteria are measurable

## Constitution Alignment
- [x] No constitution.md present in this project — when one is authored, re-verify alignment.
- [x] Migration mode is brownfield-rewrite — JPA entity model preserved per task brief.
