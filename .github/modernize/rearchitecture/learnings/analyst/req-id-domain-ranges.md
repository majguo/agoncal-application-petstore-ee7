# REQ-ID Numbering Convention for Petstore Rewrite

Use grouped REQ-ID ranges so downstream teamlead/tester can decompose by domain.

## What Happened
On agoncal-petstore/t1 the feature spec covered 10 distinct concerns (catalog, account, cart, admin, REST, security, validation, persistence, cross-cutting, deployment). Numbering them sequentially (REQ-001..REQ-040) makes traceability painful when a later phase wants "all security requirements". Used range-by-domain instead.

## Takeaway
For brownfield rewrites with many concerns, allocate REQ-ID ranges by domain rather than strict sequence:
- 001–009 Catalog (public shopping)
- 010–029 Customer account
- 030–049 Shopping cart & checkout
- 050–059 Admin CRUD
- 060–069 REST API
- 070–089 Security
- 090–099 Validation & data integrity
- 100–109 Persistence
- 110–119 Cross-cutting (logging, i18n, errors)
- 120–129 Deployment / operability

Keeps the spec scannable and lets the teamlead split tasks along range boundaries.

## History
- 2026-05-20 (agoncal-petstore/t1): initial
