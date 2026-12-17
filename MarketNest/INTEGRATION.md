# MarketNest — Member 3 + latest team integration

## Installation (Eclipse / Tomcat 9)

1. Back up both old projects and any SQLite database/volume. Extract the merged ZIP to a new directory. Do not overwrite your tested Member 3 copy.
2. Import the inner `MarketNest` folder as an Existing Maven Project. If a project of the same name already exists, use a separate Eclipse workspace or remove the project from the workspace **without deleting its contents**.
3. Stop Tomcat, remove the old application from the server, update Maven dependencies, clean the server/project, and deploy the merged project. For the first test use the bundled seed DB, not your old Member 3 database. If `MARKETNEST_DB` or `-Dmarketnest.db` is set, point it to a fresh separate path (the initializer copies the seed on startup).
4. Open `http://localhost:8080/MarketNest/` and `http://localhost:8080/MarketNest/admin.html` (adjust context/port if needed). Docker Compose still runs the application at the root context. Keep the original team `Dockerfile`, compose file and Postman collection.
5. The original team demo admin is `admin@marketnest.com` / `admin123` only for local tests, unless overridden on first startup. For public deployment use a strong `ADMIN_PASSWORD`, disable `SEED_DEMO_DATA`, and use a fresh DB or change any existing default admin credential; setting environment variables does not reset existing accounts. Do not expose a demo deployment with default credentials. 

## What changed

- Reconstructed Member 3 from the phase ZIPs in order through Phase 11. Manually merged the homepage and order links, preserving the admin link and the original catalogue controls. No copy of the user's local Eclipse workspace was available.
- Adopted the latest team's `users`, `orders`, `order_items`, `products`, `inventory_log` schema. Customer IDs in the public JSON remain `customerId`, mapped to `users.user_id`. Customer billing reads/writes the same fields the admin dashboard uses; only the fictional payment profiles 4242 and 0002 can be loaded as saved demo payment methods. Checkout computes amounts in integer cents and writes dollar values to the team's existing REAL columns.
- Kept `OrderDao` and `OrderDaoImpl` for admin reporting; renamed Member 3's class to `CustomerOrderDao`. Both use the same order tables. Checkout saves the order, lines, stock reductions and inventory log atomically. Customer and admin login use the same password verifier (new hashes use PBKDF2 SHA-256 with 600,000 rounds; both previous hash formats are supported). Customer login rejects admin and disabled accounts; changing roles in the same browser clears the other role, and admin login clears the customer cart.
- Preserved the persistent SQLite path setting and startup initializer. Added an idempotent `payment_reference` column migration for existing **team-schema** databases. Removed the obsolete public `EcomDatabase.db` file. Original seed contains only 14 products; startup creates users/orders and optional team demo data.
- **Old Member 3 schema is not compatible with this release.** Do not point the merged application at the old Member 3 test database. Existing test accounts/orders in your local workspace were not migrated; recreate test users on the new copy. Existing latest-team-schema data is intended to remain intact; back up before running the migration. The original team seed demo orders are illustrative and do not represent actual stock movements.
- Preserved the original team's admin protections and Docker setup. This is a course demo, not a production payment or authentication system. Product detail page remains a team-wide feature to review; no new product detail functionality was added in this merge. The outer repository HTML/CSS remain as supplied; run the inner Maven webapp, not the outer static mockup.

## Customer API (relative to app context)

| Method | Path |
|---|---|
| POST | /rest/auth/register |
| POST | /rest/auth/login |
| GET | /rest/auth/me |
| POST | /rest/auth/logout |
| GET, PUT | /rest/profile |
| GET, PUT | /rest/billing |
| GET | /rest/cart |
| POST | /rest/cart/items |
| PUT, DELETE | /rest/cart/items/{id} |
| POST | /rest/checkout |
| GET | /rest/orders |
| GET | /rest/orders/{id} |

## Verification before GitHub merge

- [ ] Home loads all products; search, filters and sorting work.
- [ ] Register a new fictional customer with shipping/billing and demo card; sign in; update profile.
- [ ] Guest cart survives login and registration; quantity changes, removal, totals and stock validation work.
- [ ] Declined payment 0002 leaves cart and inventory unchanged; approved payment 4242 creates order, reduces stock, clears cart and shows order summary/history.
- [ ] Sign in to Admin (use a separate browser profile or incognito window); see new customer, order, sales total and inventory reduction. Update customer details and verify customer page reflects them. Disable customer and confirm they can no longer access authenticated customer functions.
- [ ] A different customer cannot access the first customer's order; ordinary customers cannot access admin endpoints or modify products. Admin product and inventory operations still work.
- [ ] Restart with persistent DB and verify accounts/orders remain; test Docker if available. Run team's existing admin API tests on a disposable database, not production data.
- [ ] Review Git diff against the latest remote. Commit only intended changes; do not commit a runtime database containing test users, order data or private information. Keep the bundled clean seed. Push to a separate branch and open a PR.

## Verification performed during merge

- All Java source files compiled for Java 11 with real Servlet API and SQLite JDBC; REST/annotation dependencies were represented by lightweight compilation stubs (not included in the project). A full Maven/Jersey build was **not** run.
- SQLite JDBC smoke test executed startup with demo seeding, admin/customer authentication, role isolation, duplicate registration, billing and profile integration, failed/successful payments, stock and inventory history, shared admin order visibility, ownership checks, forced rollback and disabled account access; 24 assertions passed. `tests/IntegrationSmoke.java` is the harness; it modifies its supplied database, so use only a disposable copy. The ServletContext is a proxy, not a running server.
- All webapp JavaScript files passed `node --check`; local HTML asset references were checked. Seed database contains 14 products and passed SQLite integrity check. No browser, real Jersey HTTP, Maven or Docker runtime testing was performed here.
