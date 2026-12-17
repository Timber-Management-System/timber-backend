# FR-42 Customer portal (WR-09)

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/sales/fr42_customer_portal` |
| Java package | `lk.timbertrack.sales.fr42_customer_portal` |
| Frontend folder | `src/modules/sales/fr-42-customer-portal` in timber-frontend |
| Branch | `feature/fr-42-customer-portal` |
| Owner (week plan) | D20 |
| Permission area | `CUSTOMERS_SALES` (staff side) |

A customer signs in with a **CUSTOMER** user linked to their account by `auth.users.customer_id` (one per customer).
They see their own orders and deliveries, invoices, payments, approved credit notes and cases, and can raise a
complaint or return and reply on their cases. Staff invite, suspend and reactivate their access.

## Endpoints

| Method | Path | Permission | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/portal/account | signed-in customer | `PortalAccount`: `customer`, `orders`, `invoices`, `payments`, `creditNotes`, `cases` |
| POST | /api/v1/portal/cases | signed-in customer | Raise a case: `type`, `invoiceId` (needed for a return), `category`, `description` (10+ characters) |
| POST | /api/v1/portal/cases/{id}/messages | signed-in customer | Reply (`text`) on one of their own cases, not when closed |
| GET | /api/v1/sales/portal-access | CUSTOMERS_SALES.READ | Customers with `portalAccess` (NONE, INVITED, ACTIVE, SUSPENDED) and `portalInvitedAt` |
| POST | /api/v1/sales/portal-access/{code}/invite | CUSTOMERS_SALES.UPDATE | Send or resend the invite |
| POST | /api/v1/sales/portal-access/{code}/suspend | CUSTOMERS_SALES.UPDATE | Stop access, with a `reason` |
| POST | /api/v1/sales/portal-access/{code}/reactivate | CUSTOMERS_SALES.UPDATE | Restore access, with a `reason` |

## What the customer sees

The same scoping as the frontend's `scopeLedger` (`CustomerPortalService.scope`):

- only rows of their own customer; the request never names the customer, it comes from the signed-in user;
- invoices that are not drafts (void ones stay, so both sides' records match);
- payments without the staff name; only **approved** credit notes, without staff names or decision notes;
- cases without the assignee and the inspection, the resolution only once approved, and only **external** messages.

A user who is not linked to a customer gets 403 `NOT_LINKED`; a suspended customer gets 403 `SUSPENDED`. The first
visit after the invite turns INVITED into ACTIVE.

Portal cases go to the FR-41 register with channel PORTAL (`CaseService.createFromPortal`). A return names one of the
customer's issued invoices (`INVOICE_REQUIRED`, `WRONG_INVOICE`) and has no items yet: the yard inspects what came
back. The description is also the customer's first message.

## Portal access (S-24.9)

Sign-ins are made through user management (FR-02 `UserService`), so passwords, invites and sessions work as for staff:

- **Invite**: needs a contact e-mail (`NO_EMAIL`) that no other user has (`EMAIL_IN_USE`). The first invite creates the
  CUSTOMER user and e-mails a 24-hour code to set the password; later ones e-mail a new code (`UserService.resendInvite`).
  Access becomes INVITED (ACTIVE stays ACTIVE) and `portal_invited_at` is stamped. Not while suspended (`WRONG_STATUS`).
- **Suspend**: reason of 10+ characters (`REASON_REQUIRED`); the user is deactivated, which ends their sessions.
- **Reactivate**: from SUSPENDED only; the user is reactivated and access goes back to ACTIVE if they have signed in
  before, else INVITED (or NONE when never invited).

Every change is in the audit log with its reason (BR-09).

## Tables

`V2026_12_16_1400__fr42_customer_portal.sql` adds `sales.customers.portal_invited_at`, defaults `portal_access` to
NONE with a check on its values, and makes `auth.users.customer_id` unique.

Tests: `src/test/java/lk/timbertrack/sales/fr42_customer_portal/CustomerPortalIntegrationTest.java`.
