# Thymeleaf layout convention for JSF/Facelets ports

**When:** Migrating JSF `ui:composition` / `ui:define` template inheritance to Thymeleaf.

**Decision:** Use the `nz.net.ultraq.thymeleaf:thymeleaf-layout-dialect` (already on classpath
via Spring Boot starter) and mirror the legacy template hierarchy 1:1:

```
templates/
├── layout/
│   ├── template.html         ← base — html skeleton, navbar, footer
│   ├── templateShopping.html ← layout:decorate="~{layout/template}" + shopping left-nav
│   └── templateCRUD.html     ← layout:decorate="~{layout/template}" + admin left-nav
├── fragments/
│   └── paginator.html        ← th:fragment="paginator(page,pageSize,total,size,baseUrl)"
├── shopping/<page>.html      ← layout:decorate="~{layout/templateShopping}"
├── admin/<entity>/<page>.html ← layout:decorate="~{layout/templateCRUD}"
└── error/{403,4xx,5xx}.html  ← plain pages (no layout)
```

**Key page skeleton:**
```html
<html xmlns:th="http://www.thymeleaf.org"
      xmlns:layout="http://www.ultraq.net.nz/thymeleaf/layout"
      layout:decorate="~{layout/templateShopping}">
<head><title>...</title></head>
<body>
<div layout:fragment="content"> ... </div>
</body>
</html>
```

**Why:** Drop-in replacement for Facelets without inventing a new structure. The dialect
auto-merges `<head>` and lets sub-layouts redefine `layout:fragment="navigation"` etc.

**Don't:** Try to use Thymeleaf's native `th:replace` for the whole layout — it works but
loses the natural decoration semantics and forces you to repeat the doctype/html boilerplate.

**Companion:** `thymeleaf-extras-springsecurity6` for `sec:authorize` / `sec:authentication`
in the navbar (Spring Boot 3 auto-detects, no extra config).
