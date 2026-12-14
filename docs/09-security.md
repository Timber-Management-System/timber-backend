# Security

## Sign-in and sessions

- No JWT. The API uses a server session stored in PostgreSQL (Spring Session JDBC, table `auth.spring_session`),
  sent as the cookie `tms_session` (HttpOnly, Secure in production, SameSite=Lax by default).
- Session timeout: 30 minutes without activity (`SESSION_TIMEOUT`).
- Passwords: Argon2id. Minimum 12 characters. The last 5 passwords cannot be reused.
- 5 wrong passwords lock the account for 15 minutes (`423 ACCOUNT_LOCKED`). Sign-in is also rate limited per IP.
- After sign-in the session id changes (session fixation protection).

## CSRF

Because the browser sends the cookie automatically, every POST and PUT needs a CSRF token:

1. `GET /api/v1/auth/csrf` sets the readable cookie `XSRF-TOKEN`.
2. The frontend copies its value into the header `X-XSRF-TOKEN` on every POST and PUT.
3. A missing or wrong token → `403 CSRF_INVALID`.

## Roles and permissions

Permissions are `area × action`. Areas: `LICENCES_PERMITS, TREES_FELLING, TRANSPORT, PRODUCTION, INVENTORY,
CUSTOMERS_SALES, INVOICES_PAYMENTS, PROCUREMENT, REPORTS, USERS_SETTINGS`. Actions: `CREATE, READ, UPDATE, APPROVE`.
A role has a row in `auth.role_permissions` per area with four booleans. At sign-in they become authorities
`PERM_<AREA>_<ACTION>` (plus `ROLE_<CODE>`).

Every controller method has:

```java
@RequirePermission(area = Area.TRANSPORT, action = Action.UPDATE)
```

Seeded roles (change them in FR-02 user management, not in code):

| Role | Access |
| --- | --- |
| ADMIN | everything |
| MANAGER | everything, approves; users and settings read-only |
| FOREST_OFFICER | licences/permits, trees/felling (create, read, update); transport, reports read |
| TRANSPORT_OFFICER | transport (CRU); licences, trees, reports read |
| SAWMILL_SUPERVISOR | production (CRU + approve), inventory (CRU); transport, reports read |
| STOREKEEPER | inventory and procurement (CRU); production, reports read |
| SALES_OFFICER | customers/sales (CRU); inventory, invoices, reports read |
| ACCOUNTANT | invoices/payments (CRU + approve); sales, procurement, reports read |
| AUDITOR | read-only everywhere |
| CUSTOMER | customer portal only (FR-42) |

Rows that belong to one person (notifications, preferences, quiet hours, customer portal) are filtered
by the current user in the service (`scope()`), never by an id sent from the client.

## Input and output

- Validate every request DTO (`@Validated`). Limit every text with `@Size`.
- SQL only with parameters (JPA, Specifications or `JdbcTemplate` with `?`). Never concatenate user input.
- Uploaded files: the real type is checked with Apache Tika; files are stored outside the web root under a
  generated name; downloads use `Content-Disposition: attachment`.
- Error responses never contain stack traces, SQL or class names. The details are in the server log under the `traceId`.
- Never put personal data (NIC, phone, bank account) or secrets in logs.

## Secrets

- Local: `.env` (ignored by git). Test server: Render environment variables. Production: `deploy/.env` on the VPS (mode 600).
- Never commit a secret. If you did, tell an admin at once: the secret must be changed, deleting the commit is not enough.

## Supply chain

- Libraries only from Maven Central, only added by admins, versions fixed in `pom.xml`.
- GitHub Actions pinned to commit SHAs; workflows are read-only.
- The **Repo safety scan** blocks scripts, binaries, editor folders, AI-assistant files, Maven extensions,
  extra repositories, hidden characters and obfuscated code on every pull request.
- Dependabot security updates and CodeQL code scanning are on (docs/15-github-rulesets.md).
