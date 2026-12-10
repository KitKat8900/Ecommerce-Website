# MarketNest

Online store for EECS 4413. Java (JAX-RS / Jersey) back end on Tomcat, SQLite database, plain HTML/JS front end.

- Store: `/` (`index.html`)
- Customer account: `/profile.html`; shopping cart: `/cart.html`; order history: `/orders.html`
- Admin dashboard: `/admin.html`
- REST API: `/rest/...`

## Run with Docker

Needs Docker Desktop (or any Docker engine).

```sh
cd MarketNest
docker compose up --build
```

Open http://localhost:8080. The admin login is `admin@marketnest.com` / `admin123` unless you set
`ADMIN_EMAIL` / `ADMIN_PASSWORD` (see below).

Without compose:

```sh
docker build -t marketnest .
docker run -p 8080:8080 -v marketnest-data:/data -e ADMIN_PASSWORD=change-me marketnest
```

The database is kept in the `marketnest-data` volume, so rebuilding the image does not wipe orders or
accounts. To start over: `docker compose down -v`.

## Run locally (Eclipse / Tomcat)

Import as a Maven project and run on a Tomcat 9 server, or from the command line:

```sh
mvn package                     # builds target/MarketNest-0.0.1-SNAPSHOT.war
mvn org.eclipse.jetty:jetty-maven-plugin:9.4.53.v20231009:run   # quick dev server on :8080
```

Java 11+ is required.

## Configuration

| Variable | Default | Purpose |
|---|---|---|
| `MARKETNEST_DB` | bundled `WEB-INF/marketnest.db` | Path to the SQLite file. If the file does not exist it is created from the bundled copy. |
| `ADMIN_EMAIL` | `admin@marketnest.com` | Admin account created on first start. |
| `ADMIN_PASSWORD` | `admin123` | Password for that account. Set this for any public deployment. |
| `SEED_DEMO_DATA` | `true` | Adds three demo customers and a few orders when there are none, so the admin pages have data. |
| `PORT` (compose only) | `8080` | Host port. |

The admin account and demo data are only created when they are missing; changing the variables later
does not change an existing account.

## Database

`products` comes with the bundled database. On startup `database.SchemaInitializer` creates the other
tables if they are missing:

- `users`: customers and admins (`role` is `CUSTOMER` or `ADMIN`), shipping/billing address, card holder,
  last 4 digits and expiry. Full card numbers are never stored. Passwords are PBKDF2 hashes (`util.PasswordUtil`).
- `orders`, `order_items`: one row per order and per product in it. Product name and price are copied
  onto the item so history stays correct after a product is edited.
- `inventory_log`: stock changes made by admin operations and successful customer checkout.
- `orders.payment_reference`: optional simulated payment reference; automatically added for older team-schema databases.

## Admin API

All `/rest/admin/*` endpoints except `login` and `session` need an admin session (cookie from
`POST /rest/admin/login`). `POST`, `PUT` and `DELETE` on `/rest/products` also need it; `GET` stays public.
Errors come back as `{"error": "..."}`.

| Method | Path | Notes |
|---|---|---|
| POST | `/rest/admin/login` | `{"email", "password"}` |
| POST | `/rest/admin/logout` | |
| GET | `/rest/admin/session` | current admin or 401 |
| GET | `/rest/admin/stats` | revenue, counts, top products, revenue per day (30 days) |
| GET | `/rest/admin/orders` | filters: `customerId`, `productId`, `from`, `to` (`YYYY-MM-DD`) |
| GET | `/rest/admin/orders/{id}` | order with line items |
| GET | `/rest/admin/customers` | `search` matches name or email |
| GET | `/rest/admin/customers/{id}` | `{customer, orders}` |
| PUT | `/rest/admin/customers/{id}` | name, email, phone, addresses, card holder/last4/expiry |
| PUT | `/rest/admin/customers/{id}/status` | `{"active": false}` disables sign in |
| POST | `/rest/admin/products` | add a product |
| PUT | `/rest/admin/products/{id}` | edit a product |
| DELETE | `/rest/admin/products/{id}` | 409 if the product is in past orders |
| PUT | `/rest/admin/products/{id}/inventory` | `{"change": -2, "reason": "..."}` or `{"quantity": 40}` |
| GET | `/rest/admin/inventory/history` | optional `productId`, `limit` (max 500) |

## Testing the API

- curl: `BASE_URL=http://localhost:8080 ./tests/api-tests.sh` (bash; on Windows use Git Bash or WSL)
- Postman: import `tests/MarketNest.postman_collection.json`, set `baseUrl`, run the folders in order.

Both create a temporary product and delete it again. They expect the demo data (`SEED_DEMO_DATA=true`).

## Deploying to the cloud

The image is self-contained, so any host that runs a container works. For example on an AWS EC2 or
Google Cloud VM with Docker installed:

```sh
git clone <repo> && cd <repo>/MarketNest
ADMIN_PASSWORD=<something strong> PORT=80 docker compose up -d --build
```

Then open port 80 in the instance's firewall / security group. For managed platforms (Render, Railway,
Fly.io, Cloud Run) point them at `MarketNest/Dockerfile`, expose port 8080, set `ADMIN_PASSWORD`, and
mount a persistent disk at `/data`. Without a persistent disk the SQLite file resets on every redeploy.

## Customer integration

See [INTEGRATION.md](INTEGRATION.md) for the merged customer API, database compatibility notes, and local verification checklist.
