# TimberTrack backend

REST API for the Timber Management System. Spring Boot 3.5, Java 17, Maven, PostgreSQL 16.
The frontend (Next.js on Vercel) is in [timber-frontend](https://github.com/Timber-Management-System/timber-frontend).

## Quick start

```bash
git clone https://github.com/Timber-Management-System/timber-backend.git
cd timber-backend
cp .env.example .env                       # Windows PowerShell: Copy-Item .env.example .env
docker compose -f compose.dev.yml up -d    # PostgreSQL 16 + Mailpit (or use your own PostgreSQL, see docs/01)
./mvnw spring-boot:run                     # Windows PowerShell: .\mvnw.cmd spring-boot:run
```

- API: http://localhost:8080/api/v1
- Swagger UI (try every endpoint): http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health
- Dev sign-in: `admin@timbertrack.local` / `Dev-Admin-Password-2026` (all areas), plus one account per role:
  see [docs/17-dev-accounts.md](docs/17-dev-accounts.md)
- E-mails sent in dev: http://localhost:8025 (Mailpit)

Run the build and every test (no Docker needed: tests start their own PostgreSQL 16):

```bash
./mvnw verify
```

## Read these first

**New here? Start with [docs/16-developer-guide.md](docs/16-developer-guide.md)**: the full step-by-step guide for building your FR,
with your assignment, recipes and two complete, tested examples.

| Doc | What it covers |
| --- | --- |
| [docs/00-team-rules.md](docs/00-team-rules.md) | **The rules every developer must follow this week** |
| [docs/01-getting-started.md](docs/01-getting-started.md) | Install JDK 17, Git, Docker or PostgreSQL; run the server |
| [docs/02-architecture.md](docs/02-architecture.md) | Layers, packages, request flow, what is already built |
| [docs/03-coding-standards.md](docs/03-coding-standards.md) | Naming, DTOs, services, transactions, logging |
| [docs/04-api-conventions.md](docs/04-api-conventions.md) | URLs, paging, filters, versions, idempotency, errors |
| [docs/05-error-codes.md](docs/05-error-codes.md) | Every error code and HTTP status |
| [docs/06-database-guide.md](docs/06-database-guide.md) | Schemas, migrations, naming, how to add a column |
| [docs/07-business-rules.md](docs/07-business-rules.md) | BR-01 to BR-15 and how to call them |
| [docs/08-testing.md](docs/08-testing.md) | Unit, integration and architecture tests |
| [docs/09-security.md](docs/09-security.md) | Sessions, CSRF, roles, permissions, secrets |
| [docs/10-git-workflow.md](docs/10-git-workflow.md) | Branches, commits, pull requests, conflicts |
| [docs/11-vscode-setup.md](docs/11-vscode-setup.md) | Safe VS Code / IntelliJ setup and allowed extensions |
| [docs/12-team-plan-1-week.md](docs/12-team-plan-1-week.md) | Who builds which FR, day by day |
| [docs/13-fr-index.md](docs/13-fr-index.md) | Every FR with its package, endpoints and state |
| [docs/14-deployment.md](docs/14-deployment.md) | Render (test) and Hostinger VPS (production) |
| [docs/15-github-rulesets.md](docs/15-github-rulesets.md) | Branch ruleset, required checks, CodeQL (admins) |
| [docs/16-developer-guide.md](docs/16-developer-guide.md) | **How to build your FR step by step, with tested examples** |
| [docs/17-dev-accounts.md](docs/17-dev-accounts.md) | **Dev accounts for every role, signing in, smoke test** |

Your own FR package also has a `README.md` with its endpoints, tables, business rules and TODO list.

## Project layout

```
src/main/java/lk/timbertrack/
├── TimberTrackApplication.java
├── core/            platform code (security, errors, paging, audit, files, idempotency) - admins only
├── businessrules/   BR-01 ... BR-15 as plain Java classes - admins review
└── <module>/<frNN_name>/{api, api/dto, service, domain, repository}
    modules: useraccess, admin, licence, site, felling, transport, sawmill,
             inventory, sales, procurement, finance, reporting
src/main/resources/
├── application.yml, application-dev.yml, application-prod.yml
└── db/migration/    Flyway migrations (never edit an old one, always add a new one)
src/test/java/lk/timbertrack/   architecture, business-rule and integration tests
```

60 FR packages, 15 business rules, 12 database schemas, 117 tables.

## Team

24 developers, one week (14 to 20 December 2026). Admins: @chathuka55 and @Pasinduteshan7.
Every change goes through a pull request into `main`, reviewed by an admin. See [CONTRIBUTING.md](CONTRIBUTING.md).
