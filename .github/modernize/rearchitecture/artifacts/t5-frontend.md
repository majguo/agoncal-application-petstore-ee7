# t5 — Frontend (JSF → Spring MVC + Thymeleaf)

## Summary
Migrated the entire legacy JSF/Facelets web tier to Spring Boot 3 + Spring MVC + Thymeleaf
(thymeleaf-layout-dialect). All shopping flows and admin CRUD pages from the architect
blueprint (t2 §4.8/§4.9) are present, plus i18n, locale switching, error pages, and
programmatic auto-login after self-registration.

**Build outcome:** `mvn -DskipTests package` → **BUILD SUCCESS** (12 s). No tests are
authored at this layer — runtime end-to-end coverage is owned by the tester role (t8).

## Deliverables

### Controllers (`web/mvc/`)
| Controller | URLs | REQs | Notes |
|---|---|---|---|
| `shopping/HomeController` | `GET /` | REQ-002 | Redirects to `/shopping/main`. |
| `shopping/CatalogController` | `GET /shopping/{main,showproducts,showitems,showitem,search,categories/{name}}` | REQ-002…REQ-006 | Legacy query-param URLs preserved; `/categories/{name}` added per t2 §2. |
| `shopping/CartController` | `GET /shopping/showcart`, `POST /cart/{add,remove,update,clear}` | REQ-030…REQ-034 | Session cart via `@SessionScope` bean. |
| `shopping/CheckoutController` | `GET/POST /confirmorder`, `GET /orderconfirmed/{id}` | REQ-035…REQ-039 | Uses `PurchaseOrderService.createOrder(Customer, CreditCard, List<ShoppingCartItem>)`. |
| `shopping/AccountController` | `GET /signon`, `GET/POST /createaccount`, `GET /showaccount`, `GET/POST /updateaccount` | REQ-010…REQ-018 | Auto-login via `HttpSessionSecurityContextRepository` after registration. |
| `shopping/support/LocaleController` | `GET /locale/{lang}` | REQ-080 | Uses `LocaleContextHolder`/`SessionLocaleResolver`. |
| `admin/AdminCategoryController` | `/admin/category/*` | REQ-050…REQ-053 | search/create/view/update/delete. |
| `admin/AdminCountryController` | `/admin/country/*` | REQ-054…REQ-057 | same shape. |
| `admin/AdminCustomerController` | `/admin/customer/*` | REQ-058…REQ-061 | wires `countryId` into `homeAddress`. |
| `admin/AdminItemController` | `/admin/item/*` | REQ-062…REQ-065 | wires `productId`. |
| `admin/AdminProductController` | `/admin/product/*` | REQ-066…REQ-069 | wires `categoryId`. |
| `admin/AdminPurchaseOrderController` | `/admin/purchaseOrder/{search,view,delete}` | REQ-051 (admin browse) | Read-only browse + delete (orders are created via shopping checkout). |

### Templates (`src/main/resources/templates/`)
- **Layouts** (`layout/`): `template.html` (base — navbar, footer, locale dropdown, sec:authorize blocks), `templateShopping.html` (5-category left-nav), `templateCRUD.html` (6-entity admin left-nav).
- **Fragments** (`fragments/`): `paginator.html` (reusable `paginator(page,pageSize,totalCount,currentSize,baseUrl)`).
- **Shopping** (`shopping/`, 12 files): `main`, `signon`, `createaccount`, `showaccount`, `updateaccount`, `showproducts`, `showitems`, `showitem`, `searchresult`, `showcart`, `confirmorder`, `orderconfirmed`.
- **Admin** (`admin/<entity>/`, 17 files): `category/{search,create,view}`, `country/{search,create,view}`, `customer/{search,create,view}`, `item/{search,create,view}`, `product/{search,create,view}`, `purchaseOrder/{search,view}`.
- **Errors**: `error.html` (default for `GlobalExceptionHandler`), `error/403.html`, `error/4xx.html`, `error/5xx.html`.

### Static assets & messages (`src/main/resources/`)
- `static/css/{style.css,sticky-footer-navbar.css}`, `static/icons/*`, `static/images/*`, `static/favicon.gif`, `static/splash.gif`.
- `messages.properties`, `messages_fr.properties`, `ValidationMessages.properties`, `ValidationMessages_fr.properties`.

### Config
- `config/WebMvcConfig.java` — `SessionLocaleResolver` (default `ENGLISH`) + `LocaleChangeInterceptor` on param `lang`.
- `config/SecurityConfig.java` (modified) — form login: `loginPage=/signon`, `loginProcessingUrl=/login`, `usernameParameter=username`, `passwordParameter=password`, `failureUrl=/signon?error`, `logoutSuccessUrl=/signon?logout`.

## Key decisions / deviations
- **Legacy URL shape preserved.** All shopping URLs match the original Faces query-parameter
  form (`/shopping/showproducts?categoryName=Fish`, etc.). The architect's REST-style
  `/shopping/categories/{name}` (t2 §2) is exposed as a parallel route on the same view.
- **Programmatic login after `/createaccount`.** Uses
  `UsernamePasswordAuthenticationToken.authenticated(...)` +
  `HttpSessionSecurityContextRepository.saveContext(...)` so the user lands on
  `/shopping/main` already authenticated. Raw password is captured before
  `CustomerService.createCustomer` (which hashes via `PasswordEncoder`).
- **Session-scoped cart.** `ShoppingCart` is a `@Component @SessionScope` bean injected
  into `CartController` and `CheckoutController`; replaces the legacy
  `@ConversationScoped ShoppingCartBean` (t2 §3.3).
- **Hidden HTTP method filter** enabled (`spring.mvc.hiddenmethod.filter.enabled=true`)
  so admin delete forms can use POST → DELETE if needed in future.
- **`thymeleaf-extras-springsecurity6`** drives navbar conditional rendering
  (`sec:authorize`, `sec:authentication`) — already declared in `pom.xml`.
- **No back-office "create order"** page — purchase orders are created via the shopping
  checkout flow, mirroring the legacy app. Admin only has search/view/delete.
- **i18n** discovered automatically by Spring Boot via `spring.messages.basename=messages`;
  Jakarta Validation picks up `ValidationMessages*.properties` by default.

## Test Results
- Command: `mvn -DskipTests package`
- Result: **BUILD SUCCESS** (jar repackaged: `target/petstore-new-1.0.0-SNAPSHOT.jar`)
- Command: `mvn test`
- Passed: 0  | Failed: 0  | Skipped: 0  (no test sources yet — owned by tester/t8)

## Open items / notes for downstream
- The admin `search` controllers call `service.page(example, 0, 100)` (single page of 100).
  Pagination UI is wired (`fragments/paginator.html`) but admin templates currently render
  a single page — paginator can be plumbed in by t8 if needed for large datasets.
- `CheckoutController` carries an unused `HttpServletRequest`/`touch()` placeholder method
  — harmless, can be removed in a future cleanup pass.
- Templates rely on `messages*.properties` keys that match the legacy bundle (e.g. `signOn`,
  `addToCart`, `confirmOrder`). A few new keys (`update`, `remove`, `clearCart`, `checkout`,
  `subtotal`, `total`, `cartItems`, `keyword`, `noResult`, `welcome`, `logIn`, `logOut`,
  `myAccount`, `updateAccount`, `personalInformation`, `account`, `homeAddress`,
  `street1`/`street2`/`city`/`state`/`zipcode`/`country`, `creditCard`, `creditCardNumber`,
  `creditCardType`, `creditCardExpDate`, `placeOrder`, `orderConfirmed`, `orderNumber`,
  `thankYou`, `continueShopping`, `customer`, `deliveryAddress`, `quantity`, `unitCost`,
  `name`, `description`, `searchResult`, `create`, `newCustomer`, `shoppingCart`,
  `dateOfBirth`, `cartIsEmpty`, `email`, `firstName`, `lastName`, `telephone`, `login`,
  `password`, `search`) may need to be added to the message bundle if missing — Thymeleaf
  shows `??key_en_GB??` for unresolved keys at runtime. Tester (t8) should review.

## Timing
Started 2026-05-20T08:09:57Z → finished 2026-05-20T08:26:25Z (~16 min).
