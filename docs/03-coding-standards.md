# Coding standards

## General

- Java 17. Records for DTOs. No Lombok, no MapStruct: mappers are plain Java (easy to read and debug).
- 4 spaces, LF line endings, UTF-8 (`.editorconfig` does this for you). Lines under 140 characters.
- Constructor injection only (`private final` fields, one constructor). Never `@Autowired` on fields.
- One public class per file. Names in English, full words (`quantityM3`, not `qty`).
- Comments explain **why**, not what. Every public service method has a one-line Javadoc.

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Package | `lk.timbertrack.<module>.<frNN_name>.<layer>` | `lk.timbertrack.site.fr12_tree_approval.service` |
| Entity | singular noun | `Tree`, `FellingPermit` |
| Repository | `<Entity>Repository` | `TreeRepository` |
| Service | `<Resource>Service` | `FellingPermitService` |
| Controller | `<Resource>Controller` | `FellingPermitController` |
| Request DTO | `<Resource>Request` (or `<Action>Request`) | `FellingPermitRequest` |
| Response DTO | `<Resource>Response` | `FellingPermitResponse` |
| Mapper | `<Resource>Mapper` (static methods) | `FellingPermitMapper.toResponse(e)` |
| Table / column | snake_case, plural tables | `felling_permits.expires_on` |
| JSON field | camelCase | `expiresOn` |
| URL | `/<module>/<things>`, kebab-case, plural | `/licence-permit/felling-permits/{id}/approve` |
| Constant | UPPER_SNAKE | `MAX_PAGE_SIZE` |

## Controllers

```java
@PostMapping("/{id}/approve")
@RequirePermission(area = Area.LICENCES_PERMITS, action = Action.APPROVE)
@Operation(summary = "Approve a felling permit")
public FellingPermitResponse approve(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
    return service.approve(id, body);
}
```

- One line of body: call the service. No `try/catch`, no `if` on business data, no repository.
- Always `@RequirePermission` (except FR-56, WR-02 and WR-03, which every signed-in user may use).
- Use `@Validated(OnCreate.class)` for POST and `@Validated(OnUpdate.class)` for PUT.
- Return DTOs, never entities. Return `201` for create (`@ResponseStatus(HttpStatus.CREATED)`).

## DTOs

- Java records in `api/dto`. Validation annotations on the record components:
  `@NotBlank`, `@Size`, `@NotNull`, `@PositiveOrZero`, `@Digits`, `@Email`.
- Request DTOs never contain server-managed fields: `id`, `status`, `approvedBy`, totals, `createdBy`.
- Every update request has `@NotNull(groups = OnUpdate.class) Long version`.
- Response DTOs never contain secrets (`passwordHash`, tokens, encrypted fields).
- Money: `BigDecimal` with scale 2. Volumes: `BigDecimal` with scale 3 (BR-13 rounding). Never `double`.
- Dates: `LocalDate` for days, `Instant` for moments (stored as `timestamptz`, sent as ISO-8601 UTC).

## Services

- `@Service`, constructor injection, `@Transactional` on every method that writes,
  `@Transactional(readOnly = true)` on read methods.
- Check business rules **before** you change anything. Throw `BusinessRuleViolation` (from the rule class)
  or `ApiException(PlatformErrorCode.X, "message for the user")`.
- Write the audit log for every change (`audit.record(...)`). `CrudService` already does it for CRUD and actions.
- "Today" is `CompanyClock.today()` (Asia/Colombo), never `LocalDate.now()`.
- The current user is `CurrentUser.requireId()` (throws 401) or `CurrentUser.idOrNull()`.
- Reference numbers: `references.next("WO")` gives `WO-2026-000001`.

## Entities

- Extend `BaseEntity`. Columns match the migration exactly (`@Column(name = "...")`).
- No relationships (`@ManyToOne` etc.) unless you really need them: keep foreign keys as `Long` ids.
  This avoids lazy-loading errors and N+1 queries. Load related rows with their repository or service.
- Never `ddl-auto`: the schema comes only from Flyway.

## Errors and logging

- Use SLF4J: `private static final Logger log = LoggerFactory.getLogger(X.class);`
- `log.info` for business events, `log.warn` for rejected requests, `log.error` only for bugs.
- Never log passwords, tokens, cookies, full request bodies, or personal data (NIC, phone, bank account).
- Never swallow an exception. If you catch one, rethrow it as an `ApiException` with a clear message.

## SQL in services (reports)

- `JdbcTemplate` with `?` parameters only. **Never** build SQL with string concatenation of user input.
- Sort and filter fields from the request must be checked against an allow-list.
- Always page or limit results (max 100 rows per page, max 10 000 rows in an export).
