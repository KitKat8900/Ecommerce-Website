# MarketNest

MarketNest is an online store built with Java (servlets and a REST API, packaged as a WAR with Maven) and a SQLite database. It runs on Tomcat 9 inside Docker, so you do not need to install Java, Maven, Tomcat or a database server.

## 1. Source code and SQL scripts

- **Source code:** submitted on eClass. Download the code package from eClass and unzip it. The folder that contains `Dockerfile` and `docker-compose.yml` is the project folder used below.
- **SQL / database:**
  - The tables (`users`, `orders`, `order_items`, `inventory_log`) are created automatically on startup by `src/main/java/database/SchemaInitializer.java`.
  - The product catalogue ships in the template database `src/main/webapp/WEB-INF/marketnest.db`.

## 2. Docker image (Docker Hub)

The image is public on Docker Hub: <https://hub.docker.com/r/lucasjar/marketnest>

```
docker pull lucasjar/marketnest:latest
```

## 3. How to run the project

Requirement: [Docker Desktop](https://www.docker.com/products/docker-desktop/) installed and **running**.

### Option A: run the published image (no source code needed)

Open a terminal (PowerShell, Command Prompt or bash) and run these commands in order:

```
docker pull lucasjar/marketnest:latest
docker run -d --name marketnest -p 8080:8080 -e MARKETNEST_DB_PATH=/data/marketnest.db -v marketnest-data:/data lucasjar/marketnest:latest
```

Wait about 20 seconds for Tomcat to start, then open <http://localhost:8080>.

What the options do:

| Option | Purpose |
| --- | --- |
| `-d` | Run in the background. |
| `--name marketnest` | Name the container so it can be stopped and started easily. |
| `-p 8080:8080` | Make the site available at `http://localhost:8080`. If port 8080 is busy, use `-p 8081:8080` and open `http://localhost:8081`. |
| `-e MARKETNEST_DB_PATH=/data/marketnest.db` | Tells the app to keep its database in `/data`. |
| `-v marketnest-data:/data` | Stores `/data` in a Docker volume so customers and orders survive restarts. |

Useful commands:

```
docker logs marketnest          # view the log (look for "Connecting to database: /data/marketnest.db")
docker stop marketnest          # stop (data is kept)
docker start marketnest         # start again
docker rm -f marketnest         # remove the container (data is still kept in the volume)
docker volume rm marketnest-data  # delete all saved data (reset the store)
```

### Option B: build from the source code with Docker Compose

1. Open a terminal and use `cd` to go to the project folder (the one that contains `docker-compose.yml`).
2. Run:

```
docker compose up --build
```

3. When the log shows the server has started, open <http://localhost:8080>.

To stop, press `Ctrl+C` (or run `docker compose down`). Data is kept. `docker compose down -v` also deletes the data volume and resets the store.

## 4. Logins

- **Admin:** `admin@marketnest.com` / `admin123`
- **Demo customers** (all with password `password123`): `jane.doe@example.com`, `sam.lee@example.com`, `priya.patel@example.com`
- You can also register a new customer account from the site.

## 5. How the app uses Docker and `marketnest.db`

1. The `Dockerfile` builds the project with Maven (`mvn package`) and deploys the WAR to Tomcat 9 as `ROOT.war`. Tomcat 9 is used because the code uses the `javax.servlet` packages.
2. The pages and the REST API are served by the same Tomcat server on port 8080.
3. The app reads the environment variable `MARKETNEST_DB_PATH` (`/data/marketnest.db`), which points into the Docker volume.

| Location | Purpose |
| --- | --- |
| `src/main/webapp/WEB-INF/marketnest.db` | **Template only.** Contains the product catalogue. Editing it does not change a running container. |
| `/data/marketnest.db` (Docker volume) | **The live database.** Used by the running app and kept between restarts. |

On startup, `SchemaInitializer`:

1. Copies the template database to `/data/marketnest.db` if it does not exist yet (first run only).
2. Creates the application tables if they are missing.
3. Creates the admin account if none exists.
4. Adds a few demo customers and orders if `SEED_DEMO_DATA` is not `false` and there are no customers or orders yet.

Because the live database is created only once, changes to the template will not appear in an existing volume. To start fresh, remove the volume (see the commands above).

## 6. Configuration (optional environment variables)

| Variable | Default | Description |
| --- | --- | --- |
| `MARKETNEST_DB_PATH` | `/data/marketnest.db` | Location of the SQLite file inside the container. |
| `PORT` | `8080` | Host port (Docker Compose only). |
| `ADMIN_EMAIL` | `admin@marketnest.com` | Admin email, used when the admin account is first created. |
| `ADMIN_PASSWORD` | `admin123` | Admin password, used when the admin account is first created. |
| `SEED_DEMO_DATA` | `true` | Set to `false` to skip demo customers and orders. |

`ADMIN_EMAIL`, `ADMIN_PASSWORD` and `SEED_DEMO_DATA` only apply to a new database. For `docker run`, pass them with `-e NAME=value`.

## 7. Viewing and backing up the live database

Copy it out of the running container, then open the copy in [DB Browser for SQLite](https://sqlitebrowser.org/):

```
docker cp marketnest:/data/marketnest.db ./check.db
```

(With Docker Compose, use `docker compose cp marketnest:/data/marketnest.db ./check.db`.) The copy is for inspection only; changes to it are not sent back to the app.

## 8. Troubleshooting

- **`Cannot connect to the Docker daemon` or similar:** start Docker Desktop and wait until it says it is running.
- **`port is already allocated`:** another program uses port 8080. Use `-p 8081:8080` and open `http://localhost:8081`.
- **`container name "/marketnest" is already in use`:** run `docker rm -f marketnest` and try again.
- **Page does not load right away:** wait a few more seconds and check `docker logs marketnest`.
- **Customers disappear after a restart:** make sure the container was started with the `-v marketnest-data:/data` and `-e MARKETNEST_DB_PATH=/data/marketnest.db` options, and that the log shows `Connecting to database: /data/marketnest.db`.
