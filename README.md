# MarketNest

MarketNest is a Java web application (Maven, packaged as a WAR and served by Tomcat 9) with a SQLite database. It runs in Docker, and the database is stored in a Docker volume so data is kept between restarts.

## Requirements

- [Docker Desktop](https://www.docker.com/products/docker-desktop/) (includes Docker Compose)

## Quick start

From the project folder (the one containing `docker-compose.yml`):

```bash
docker compose up --build
```

Then open <http://localhost:8080>.

- `--build` is only needed the first time and after you change the code.
- To run in the background, add `-d`. To stop it, press `Ctrl+C` (or run `docker compose down`).

## How Docker runs the app

1. The `Dockerfile` builds the project with Maven (`mvn package`) and deploys the resulting WAR to Tomcat as `ROOT.war`.
2. `docker-compose.yml` starts the `marketnest` service, publishes port `8080`, and mounts a named volume (`marketnest-data`) at `/data` inside the container.
3. The container reads `MARKETNEST_DB_PATH=/data/marketnest.db`, so the app opens its database from the volume.

## How the database (`marketnest.db`) works

| Location | Purpose |
| --- | --- |
| `src/main/webapp/WEB-INF/marketnest.db` | **Template only.** Ships with the product catalogue (`products` table). Editing this file does not change a running container. |
| `/data/marketnest.db` (in the Docker volume) | **The live database.** Used by the running app. Survives restarts and rebuilds. |

On startup, `SchemaInitializer` does the following:

1. If `/data/marketnest.db` does not exist yet (first run), it copies the template into the volume.
2. It creates the app's tables if they are missing: `users`, `orders`, `order_items`, `inventory_log`.
3. It creates the admin account if no admin exists.
4. If `SEED_DEMO_DATA` is not `false`, it adds a few demo customers and orders (only when there are no customers or orders yet).

Because the volume copy is created only once, schema or catalogue changes you make to the template **will not appear** in an existing volume. To start fresh from the template, reset the volume (see below).

### Check the log

When the app connects, the log shows:

```
Connecting to database: /data/marketnest.db
```

If it shows a different path, the app is not using the volume.

## Configuration

Set these in `docker-compose.yml` (or in a `.env` file next to it).

| Variable | Default | Description |
| --- | --- | --- |
| `MARKETNEST_DB_PATH` | `/data/marketnest.db` | Path of the SQLite file inside the container. Keep it inside the mounted `/data` folder. |
| `PORT` | `8080` | Port on your machine. |
| `ADMIN_EMAIL` | `admin@marketnest.com` | Admin login email (used when the admin is first created). |
| `ADMIN_PASSWORD` | `admin123` | Admin password (used when the admin is first created). **Change this before sharing or deploying.** |
| `SEED_DEMO_DATA` | `true` | Set to `false` to skip the demo customers and orders. |

`ADMIN_EMAIL`, `ADMIN_PASSWORD` and `SEED_DEMO_DATA` only take effect on a fresh database. They do not change an existing volume.

## Viewing the live database

To inspect the data with [DB Browser for SQLite](https://sqlitebrowser.org/), copy it out of the running container and open the copy:

```bash
docker compose cp marketnest:/data/marketnest.db ./check.db
```

Edit or browse `check.db` only for inspection. Changes to the copy are not sent back to the app.

## Back up and restore

Back up:

```bash
docker compose cp marketnest:/data/marketnest.db ./backup-marketnest.db
```

Restore (with the container running, replace the live file, then restart):

```bash
docker compose cp ./backup-marketnest.db marketnest:/data/marketnest.db
docker compose restart marketnest
```

## Reset everything

This deletes the volume, including all customers, orders and inventory history. The next start recreates the database from the template.

```bash
docker compose down -v
docker compose up --build
```

Plain `docker compose down` (without `-v`) keeps your data.

## Default logins

- Admin: the `ADMIN_EMAIL` and `ADMIN_PASSWORD` above (default `admin@marketnest.com` / `admin123`).
- Demo customers (if `SEED_DEMO_DATA` is on): `jane.doe@example.com`, `sam.lee@example.com`, `priya.patel@example.com`, all with password `password123`.

Change or disable these before any real deployment.

## Troubleshooting

- **`service "marketnest" is not running`**: the container exited. Run `docker compose up --build` without `-d` and read the first error in the log.
- **Build fails with a compilation error**: fix the Java error shown by Maven, then rebuild.
- **Users disappear after a restart**: check that the log shows `Connecting to database: /data/marketnest.db` and that the compose file mounts the volume at `/data`.
- **Template changes don't show up**: the volume copy already exists. Reset the volume (above) or edit the live data.
