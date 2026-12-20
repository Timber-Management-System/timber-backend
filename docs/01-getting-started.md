# Getting started

## 1. Install the tools

| Tool | Version | Windows | macOS / Linux |
| --- | --- | --- | --- |
| JDK | 17 (Eclipse Temurin) | `winget install EclipseAdoptium.Temurin.17.JDK` | https://adoptium.net or `sdk install java 17-tem` |
| Git | latest | `winget install Git.Git` (includes Git Bash) | `brew install git` / package manager |
| Docker Desktop | latest | `winget install Docker.DockerDesktop` | https://www.docker.com/products/docker-desktop |
| or PostgreSQL | 16 | `winget install PostgreSQL.PostgreSQL.16` | `brew install postgresql@16` |

You do **not** need to install Maven: the repo has the Maven wrapper (`./mvnw`, `mvnw.cmd`), which downloads Maven 3.9.16
from Maven Central the first time.

Check:

```bash
java -version      # must say 17
git --version
docker --version   # if you use Docker
```

If `java -version` shows another version, set `JAVA_HOME` to the JDK 17 folder (Windows: System → Environment Variables).

## 2. Clone

```bash
git clone https://github.com/Timber-Management-System/timber-backend.git
cd timber-backend
cp .env.example .env
```

## 3. Start the database

### Option A: Docker (recommended)

```bash
docker compose -f compose.dev.yml up -d
```

This starts PostgreSQL 16 on `localhost:5432` and Mailpit (catches e-mails) on http://localhost:8025.
Port already in use on your machine? See [Change the local ports](#change-the-local-ports) below.
The first start runs `db/init/01-roles.sql`: it creates the `timbertrack` database and two users:
`timber_migrator` (owns the tables, used by Flyway) and `timber_app` (used by the API: no DDL, no DELETE).

Start over with an empty database: `docker compose -f compose.dev.yml down -v`, then `up -d` again.

### Option B: PostgreSQL installed on your machine

Open psql as the `postgres` superuser and run the contents of `db/init/01-roles.sql`. The passwords in that file
match `.env.example`. If you change them, change `.env` too.

## 4. Run the server

```bash
./mvnw spring-boot:run          # Git Bash, macOS, Linux
.\mvnw.cmd spring-boot:run      # Windows PowerShell / cmd
```

On start-up Flyway creates all 12 schemas and 117 tables, adds the seed data (roles, permissions, species,
volume settings, locations) and the dev profile creates the dev accounts from `.env`: `admin@timbertrack.local` /
`Dev-Admin-Password-2026` and one account per role. They are put back on every start (unlocked, no MFA, same
password). Full list and how to test with them: [17-dev-accounts.md](17-dev-accounts.md).

| URL | What |
| --- | --- |
| http://localhost:8080/swagger-ui.html | Swagger UI: every endpoint, with "Try it out" |
| http://localhost:8080/actuator/health | `{"status":"UP"}` when the API and database are fine |
| http://localhost:8025 | Mailpit inbox (dev e-mails) |

## 5. Sign in from Swagger UI or curl

The API uses a session cookie and CSRF protection (docs/09-security.md):

```bash
# 1. get the CSRF cookie
curl -c cookies.txt http://localhost:8080/api/v1/auth/csrf
# 2. sign in (copy the XSRF-TOKEN value from cookies.txt into the header)
curl -b cookies.txt -c cookies.txt -H "X-XSRF-TOKEN: <token>" -H "Content-Type: application/json" \
     -d '{"email":"admin@timbertrack.local","password":"Dev-Admin-Password-2026"}' \
     http://localhost:8080/api/v1/auth/login
# 3. call the API
curl -b cookies.txt http://localhost:8080/api/v1/auth/me
```

In Swagger UI, call `GET /api/v1/auth/csrf` and then `POST /api/v1/auth/login` (Swagger sends the cookie for you;
copy the XSRF-TOKEN value into the `X-XSRF-TOKEN` header field for POST and PUT calls).

## 6. Run the tests

```bash
./mvnw verify
```

The tests start their own embedded PostgreSQL 16 (no Docker needed), run every migration, and check the
architecture rules, the business rules and the main API flows. The first run downloads the PostgreSQL binaries.

## 7. Connect the frontend

In timber-frontend, set the API URL to `http://localhost:8080/api/v1` in `.env.local` (see that repo's README).
`TT_CORS_ALLOWED_ORIGINS` in this repo's `.env` must include the frontend's address (`http://localhost:3000`).

## Problems

| Problem | Fix |
| --- | --- |
| `Connection refused` to port 5432 | The database is not running: `docker compose -f compose.dev.yml up -d` |
| `Bind for 127.0.0.1:5432 failed: port is already allocated` (or 1025 / 8025) | Something else uses that port, often a PostgreSQL you installed. See [Change the local ports](#change-the-local-ports) |
| `password authentication failed` | `.env` passwords do not match the database users. Reset with `down -v` / `up -d` |
| `Port 8080 already in use` | Another server is running. Stop it, or set `PORT=8081` in `.env` |
| `Migration checksum mismatch` | Someone edited an old migration. Never do that; ask an admin. Locally: `down -v`, `up -d` |
| `./mvnw: Permission denied` | `chmod +x mvnw` (or run `sh mvnw ...`) |
| Tests fail with "Could not start embedded PostgreSQL" on Windows | Run the terminal as your normal user (not Administrator), and make sure the path has no non-English letters |
| 403 `CSRF_INVALID` | Send the `X-XSRF-TOKEN` header with the value of the `XSRF-TOKEN` cookie |

## Change the local ports

The Docker containers use these ports on your machine. Each one comes from your own `.env` (never committed),
so you can change it without changing anything for the rest of the team.

| `.env` setting | Default | Used for |
| --- | --- | --- |
| `DB_PORT` | 5432 | Docker PostgreSQL, and the port the API connects to |
| `MAIL_PORT` | 1025 | Mailpit SMTP, and the port the API sends e-mail to |
| `MAILPIT_UI_PORT` | 8025 | Mailpit inbox in the browser |
| `PORT` | 8080 | The API itself |

Example: PostgreSQL is already installed on your machine and uses 5432.

1. Find a free port. Git Bash: `netstat -ano | grep 5433` (nothing printed = free).
   PowerShell: `Get-NetTCPConnection -LocalPort 5433` (an error = free).
2. In `.env` (not `.env.example`) set `DB_PORT=5433`.
   If your `.env` still has a line `DB_URL=jdbc:postgresql://localhost:5432/timbertrack`, delete it or put `#` in
   front of it: `DB_URL` wins over `DB_PORT`.
3. Restart the containers: `docker compose -f compose.dev.yml down`, then `docker compose -f compose.dev.yml up -d`.
   Your data stays (only `down -v` deletes it).
4. Check: `docker compose -f compose.dev.yml ps` shows `127.0.0.1:5433->5432/tcp`.
5. Start the API as usual (`./mvnw spring-boot:run`). It connects to `localhost:5433`.
6. SQL tools (DBeaver, pgAdmin) connect to `localhost:5433`, database `timbertrack`, user `timber_app`.

Inside Docker, PostgreSQL still listens on 5432; only the port on your machine changes.
Tests are not affected: they start their own embedded PostgreSQL.
