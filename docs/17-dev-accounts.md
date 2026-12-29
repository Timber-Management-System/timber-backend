# 17. Dev accounts: signing in and testing locally

Every developer signs in with the same dev accounts. Please don't add users by SQL, switch security off or fake a
session to get in: use these accounts. If one of them does not work, restart the API (see "When sign-in fails").

## The accounts

The API makes these accounts when it starts with the **dev** profile (the default for `./mvnw spring-boot:run`). Every
account has the same password: **`Dev-Admin-Password-2026`** (`TT_DEV_ADMIN_PASSWORD` in `.env`).

| Sign in with | Employee ID | Role | Use it for |
| --- | --- | --- | --- |
| `admin@timbertrack.local` | `DEV-ADMIN` | Administrator | Everything: all 10 areas with create, read, update and approve |
| `checker@timbertrack.local` | `DEV-CHECKER` | Administrator | Approving what `admin` entered (BR-07: nobody approves their own work) |
| `accountant@timbertrack.local` | `DEV-ACCOUNTANT` | Accountant | Invoices, payments, finance screens |
| `auditor@timbertrack.local` | `DEV-AUDITOR` | Auditor | Read-only checks, audit log |
| `compliance@timbertrack.local` | `DEV-COMPLIANCE` | Compliance officer | Licences, permits, quota |
| `field-team@timbertrack.local` | `DEV-FIELD-TEAM` | Field team | Tree survey, felling, offline capture (no approve) |
| `forestry-supervisor@timbertrack.local` | `DEV-FORESTRY-SUPERVISOR` | Forestry supervisor | Approving field work |
| `management@timbertrack.local` | `DEV-MANAGEMENT` | Management | Dashboards and reports |
| `owner@timbertrack.local` | `DEV-OWNER` | Company owner | Dashboards and reports |
| `purchasing@timbertrack.local` | `DEV-PURCHASING` | Purchasing | Procurement |
| `sales@timbertrack.local` | `DEV-SALES` | Sales officer | Customers, quotations, orders, dispatch |
| `sawmill-manager@timbertrack.local` | `DEV-SAWMILL-MANAGER` | Sawmill manager | Log receiving, production, grading |
| `transport@timbertrack.local` | `DEV-TRANSPORT` | Transport coordinator | Trips, vehicles, reconciliation |
| `yard-manager@timbertrack.local` | `DEV-YARD-MANAGER` | Yard / mill manager | Stock, stock take |
| `customer@timbertrack.local` | | Customer | Customer portal (FR-42), linked to customer `DEV-CUST-001` |

You can sign in with the e-mail or the employee ID. The role list comes from the database: if a role is added, its
account appears on the next start (`<role code in lower case, _ as ->@timbertrack.local`). The API log prints the
full list at start-up ("Dev accounts ready").

### What the API does on every start (dev profile only)

- creates any dev account that is missing,
- puts each one back: password from `.env`, account active and unlocked, no forced password change, no
  authenticator (MFA), and its role added again.

So a locked account, a changed password or an MFA set-up on a shared dev account is undone by a restart. Other users
you create through the app are never touched. To keep your own changes to the dev accounts, set
`TT_DEV_RESET_ON_START=false` in `.env`.

The dev accounts are never made with `SPRING_PROFILES_ACTIVE=prod` (test server and production).

## Run it locally (backend + frontend)

1. Backend (`timber-backend`):

   ```bash
   cp .env.example .env                       # once
   docker compose -f compose.dev.yml up -d    # PostgreSQL + Mailpit
   ./mvnw spring-boot:run                     # Windows: .\mvnw.cmd spring-boot:run
   ```

   Wait for `Dev accounts ready` in the log. Check http://localhost:8080/actuator/health shows `UP`.

2. Frontend (`timber-frontend`), in `.env.local`:

   ```bash
   NEXT_PUBLIC_USE_MOCK_API=false
   BACKEND_URL=http://localhost:8080
   NEXT_PUBLIC_API_URL=/api/v1
   ```

   Then `npm run dev` and open http://localhost:3000/login. Sign in with `admin@timbertrack.local` /
   `Dev-Admin-Password-2026`.

   The accounts in the frontend README (`admin@timberco.lk`, `Timber@123`) are **mock mode only**
   (`NEXT_PUBLIC_USE_MOCK_API=true`). They do not exist in the backend, so with the real API they always give
   "wrong password".

## Smoke test (do this after every pull)

1. Sign in as `admin@timbertrack.local`. The sidebar shows every area.
2. Open your FR's page. The list loads with no error banner.
3. Create a record, edit it, and do one workflow step (submit, approve, void...). Check the change is still there
   after a page refresh.
4. For an approval: enter the record as `admin`, sign out, sign in as `checker@timbertrack.local` and approve it.
   Approving your own record must be refused (BR-07).
5. Sign in with the role that really does this work (table above) and check what it can and cannot do.
6. Open My profile: details load, Save works, Active sessions shows this browser.

The same from the command line, without the frontend:

```bash
curl -s -c cj -b cj http://localhost:8080/api/v1/auth/csrf > /dev/null
XSRF=$(grep XSRF-TOKEN cj | awk '{print $7}')
curl -s -c cj -b cj -H "X-XSRF-TOKEN: $XSRF" -H 'Content-Type: application/json' \
     -d '{"identifier":"admin@timbertrack.local","password":"Dev-Admin-Password-2026"}' \
     http://localhost:8080/api/v1/auth/login
curl -s -b cj http://localhost:8080/api/v1/auth/me             # your user, role and 40 permissions
curl -s -b cj 'http://localhost:8080/api/v1/felling/work-orders?pageSize=5'
```

In Swagger UI (http://localhost:8080/swagger-ui.html), run `GET /auth/csrf` and then `POST /auth/login` with the
body above; the browser keeps the cookies for the other calls.

## When sign-in fails

| What you see | Why | Fix |
| --- | --- | --- |
| Wrong e-mail, employee ID or password | You used a mock-mode account, or `TT_DEV_ADMIN_PASSWORD` in your `.env` is different | Use the accounts above. The password is whatever `.env` says. Restart the API after changing it |
| Account locked | 5 wrong passwords | Restart the API (dev accounts are unlocked on start) |
| Too many attempts (429) | More than 10 sign-ins a minute from your machine | Wait a minute |
| Asks for an authenticator code | Someone set up MFA on that dev account | Restart the API |
| `Invalid CORS request` (403) | The frontend runs on a port or host the API does not allow | Fixed for any `localhost` / `127.0.0.1` port in the dev profile. Elsewhere add the origin to `TT_CORS_ALLOWED_ORIGINS` |
| `CSRF_INVALID` (403) | The request has no `X-XSRF-TOKEN` header | Call `GET /auth/csrf` first and send the cookie's value in the header. The frontend does this for you |
| 401 on every page in the frontend | The frontend does not reach the API | Check `BACKEND_URL` and `NEXT_PUBLIC_USE_MOCK_API=false` in `.env.local`, then restart `npm run dev` |
| Profile page opens on its own | The account must change its password | Change it there (not for dev accounts: they are reset on start) |
| No `Dev accounts ready` in the log | The API runs with another profile, or `TT_DEV_ADMIN_PASSWORD` is empty | Unset `SPRING_PROFILES_ACTIVE`, check `.env` |

Old database? Nothing to do: the dev accounts are added to whatever is there on the next start. To start completely
clean: `docker compose -f compose.dev.yml down -v`, then `up -d` again.

## Test server and production

The prod profile has no dev accounts. The first admin of a new server comes from two settings,
`TT_BOOTSTRAP_ADMIN_EMAIL` and `TT_BOOTSTRAP_ADMIN_PASSWORD` (a strong password). The API creates that admin once,
only when there is no active admin, and asks for a new password at the first sign-in. Remove both settings afterwards.
That admin then creates real users on Users (FR-02). See [14-deployment.md](14-deployment.md).
