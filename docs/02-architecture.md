# Architecture

## Layers

Every FR package has the same four layers. Each layer may only call the layer below it.

```
HTTP request
   │
   ▼
api/            @RestController: reads the request, validates it (@Validated), calls ONE service method,
   │            returns a DTO. No business logic. No repositories. Has @RequirePermission.
   ▼
service/        @Service: business logic, business rules, transactions (@Transactional), audit log,
   │            mapping entity ⇄ DTO (plain Java *Mapper classes).
   ▼
repository/     Spring Data JPA interfaces (extend BaseRepository). Only services use them.
   │
   ▼
domain/         JPA entities (@Entity), one per table. Extend BaseEntity (id, version, created_*, updated_*).
   │
   ▼
PostgreSQL      tables created by Flyway migrations (src/main/resources/db/migration)
```

`src/test/java/lk/timbertrack/architecture/ArchitectureTest.java` checks these rules on every build:

- controllers (`..api..`) never use repositories
- domain classes never use api or service classes
- repositories are only used by services and repositories
- a module's repositories are only used inside that module (other modules call its services)
- `core` never depends on a feature module
- business rules are plain Java (no Spring, no JPA, no repositories)
- every `*Controller` lives in an `api` package

## Packages

```
lk.timbertrack
├── TimberTrackApplication
├── core                        shared platform code (admins only)
│   ├── audit                   AuditService: writes admin.audit_log (who, what, old, new, traceId)
│   ├── config                  AppProperties (timbertrack.* settings), OpenAPI, scheduling + ShedLock
│   ├── crud                    CrudService: list / get / create / update / transition for any entity
│   ├── dev                     DevDataSeeder: first admin user in the dev profile
│   ├── error                   ErrorCode, PlatformErrorCode, ApiException, NotFound..., NotImplementedYet...
│   ├── files                   upload / download (admin.files), real file type check, SHA-256 dedupe
│   ├── idempotency             Idempotency-Key header: a retried POST returns the first response
│   ├── persistence             BaseEntity, BaseRepository, HasStatus, HasApproval, JPA auditing
│   ├── reference               ReferenceGenerator: WO-2026-000001 style numbers
│   ├── security                session login, CSRF, @RequirePermission, CurrentUser, Area, Action
│   ├── time                    CompanyClock: "today" in Asia/Colombo
│   └── web                     ApiPaths, ApiError, PageQuery, PageResponse, ActionRequest, filters, handler
├── businessrules               BR-01 ... BR-15 (plain Java, unit tested)
└── <module>.<frNN_name>        one package per FR: api, api.dto, service, domain, repository
```

Modules and their database schemas:

| Module package | Schema | FRs |
| --- | --- | --- |
| `useraccess` | `auth` | FR-01, FR-02 |
| `admin` | `admin` | FR-03, FR-56, FR-57, FR-58 |
| `licence` | `licence` | FR-04, FR-05, FR-06, FR-07, FR-08, FR-09 |
| `site` | `site` | FR-10, FR-11, FR-12, FR-13, FR-14 |
| `felling` | `felling` | FR-15, FR-16, FR-17, FR-18, FR-19 |
| `transport` | `transport` | FR-20, FR-21, FR-22, FR-23 |
| `sawmill` | `sawmill` | FR-24, FR-25, FR-26, FR-27, FR-28 |
| `inventory` | `inventory` | FR-29, FR-30, FR-31, FR-32, FR-33, FR-34 |
| `sales` | `sales` | FR-35, FR-36, FR-37, FR-38, FR-39, FR-40, FR-41, FR-42, FR-43 |
| `procurement` | `procurement` | FR-44, FR-45 |
| `finance` | `finance` | FR-46, FR-47, FR-48, FR-49 |
| `reporting` | `reporting` | FR-50, FR-51, FR-52, FR-53, FR-54, FR-55, WR-02, WR-03 |

## How a request flows

`POST /api/v1/licence-permit/felling-permits/42/approve` with body `{"version": 3}`:

1. `TraceIdFilter` gives the request a `traceId` (also in the `X-Trace-Id` response header and every log line).
2. Spring Security checks the `tms_session` cookie and the `X-XSRF-TOKEN` header.
3. `NoDeleteFilter` answers 405 to any DELETE (BR-09). `IdempotencyFilter` replays a retried POST.
4. `FellingPermitController.approve` has `@RequirePermission(area = LICENCES_PERMITS, action = APPROVE)`.
   `PermissionAspect` checks the user has `PERM_LICENCES_PERMITS_APPROVE`, otherwise 403 `FORBIDDEN`.
5. `FellingPermitService.approve` runs your business checks (TODO), then `transition(...)`:
   loads the row (404), checks `version` (409), checks the status is allowed (409 `INVALID_STATUS`),
   checks BR-07 maker-checker (403), sets `approved_by` / `approved_at`, changes the status, saves, writes the audit log.
6. The controller returns `FellingPermitResponse` as JSON. Any exception becomes one `ApiError` body
   (`GlobalExceptionHandler`, docs/05-error-codes.md).

## What is already built

| Part | State |
| --- | --- |
| All 117 tables, foreign keys, indexes, checks, seed data | Done (Flyway) |
| Entities, repositories, DTOs, mappers for every table | Done |
| List / get / create / update for every resource, with paging, filters, sort, search, version check, audit | Done |
| Status actions (submit, approve, reject, cancel ...) with status checks and BR-07 | Done, business checks are TODO |
| Child lists (lots of a permit, lines of an order ...) | Done |
| Sign-in, sign-out, me, change password, CSRF, roles and permissions | Done (FR-01) |
| System settings (FR-58), file upload/download, idempotency, audit log writing, reference numbers | Done |
| BR-01 ... BR-15 rule classes with unit tests | Done, FR services must call them |
| Reports, searches, PDF/CSV exports, imports, scheduled jobs, special workflows | TODO (return 501) |

Each FR README lists exactly what is left.

## CrudService

Every resource service extends `CrudService<Entity, Request, Response>`. You get:

| Method | What it does |
| --- | --- |
| `list(PageQuery, Map params)` | paging (1-based, max 100), `sort=field,asc`, `q=` search, any filter field |
| `get(id)` | one row or 404 |
| `create(request)` | new entity → `apply` → `beforeCreate` → save → `afterCreate` → audit |
| `update(id, request)` | load → version check → `beforeUpdate` → `apply` (non-null fields) → save → audit |
| `transition(id, body, verb, from, to, approval, change)` | status change with every check (see above) |
| `load(id)`, `checkVersion`, `requireReason` | helpers for your own methods |

Hooks you fill in: `beforeCreate`, `beforeUpdate`, `afterCreate`, and the action methods.
For anything that is not plain CRUD (reports, imports, special workflows), write a normal service method.

## Cross-module calls

Need data from another module? Inject that module's **service** and call a public method.
For read-only reports that join many schemas, use `JdbcTemplate` with plain SQL in your own service
(reporting FRs do this). Never inject another module's repository: the architecture test fails.
