# Developer guide: how to build your FR, step by step

This is the full guide for every developer on the TimberTrack backend. Read it once from top to bottom before
you write code, then keep it open while you work. The other docs go deeper on single topics; this one tells you
**what to do, in which order, and how**.

> Rules you must follow all week are in [00-team-rules.md](00-team-rules.md): your own GitHub account,
> no AI signatures in commits, only your own FR package, never edit an old migration.

## Contents

1. [What you get and what you build](#1-what-you-get-and-what-you-build)
2. [Your assignment](#2-your-assignment)
3. [Before you write code (Day 1 checklist)](#3-before-you-write-code-day-1-checklist)
4. [Understand your package](#4-understand-your-package)
5. [The workflow for one FR](#5-the-workflow-for-one-fr)
6. [Recipes with code](#6-recipes-with-code)
7. [Worked example A: a workflow endpoint (FR-12 approve a tree)](#7-worked-example-a-a-workflow-endpoint-fr-12-approve-a-tree)
8. [Worked example B: a report endpoint (FR-50 permit utilisation)](#8-worked-example-b-a-report-endpoint-fr-50-permit-utilisation)
9. [Notes for each module](#9-notes-for-each-module)
10. [Testing checklist](#10-testing-checklist)
11. [Working with the frontend](#11-working-with-the-frontend)
12. [Pull request checklist](#12-pull-request-checklist)
13. [Common mistakes and how to fix them](#13-common-mistakes-and-how-to-fix-them)
14. [Getting help](#14-getting-help)

---

## 1. What you get and what you build

The repository is not empty. For **every** FR the admins have already generated and tested:

| Already done for you | Where |
| --- | --- |
| The database tables of your FR, with keys, checks and seed data | `src/main/resources/db/migration` |
| One JPA entity and one repository per table | `domain/`, `repository/` |
| Request and response DTOs and a plain Java mapper | `api/dto/`, `service/*Mapper.java` |
| List / get / create / update endpoints with paging, filters, search, version check and audit log | `api/*Controller.java`, `service/*Service.java` |
| Status actions (submit, approve, reject, cancel ...) with status checks and BR-07 maker-checker | action methods in `service/*Service.java` |
| Child endpoints (lines of an order, lots of a permit ...) | `GET/POST /{id}/<children>` |
| Security (session, CSRF, roles, `@RequirePermission`), errors, files, idempotency | `core/` |
| The 15 business-rule classes with unit tests | `businessrules/` |

**What you build** is the business logic that a generator cannot know:

- the checks in `beforeCreate` / `beforeUpdate` hooks (marked `TODO(FR-NN)`),
- the business-rule calls inside the status actions (marked `TODO(FR-NN)`),
- every endpoint that answers **501** today (reports, searches, exports, imports, special workflows), marked
  `NotImplementedYetException`,
- scheduled jobs (FR-07, FR-55),
- the tests for all of the above,
- and the fit with the frontend screen of your FR.

Your package `README.md` lists every one of these for your FR, with the endpoint table and the business rules.

---

## 2. Your assignment

Find your slot. Write your GitHub username in [12-team-plan-1-week.md](12-team-plan-1-week.md) in your first pull request
(`docs(team): add my name`). Each FR has its own package README with the full TODO list: open it from the links below.

| Slot | FR (package README) | Branch | Frontend folder | Business rules | Needs from |
| --- | --- | --- | --- | --- | --- |
| Lead A - @chathuka55 | [FR-01 Authentication and roles](../src/main/java/lk/timbertrack/useraccess/fr01_authentication/README.md) | `feature/fr-01-authentication` | `src/modules/user-access/fr-01-authentication` | - | - |
| Lead B - @Pasinduteshan7 | [FR-55 Export and scheduled reports](../src/main/java/lk/timbertrack/reporting/fr55_export_scheduled/README.md) | `feature/fr-55-export-scheduled` | `src/modules/reports/fr-55-export-scheduled` | - | FR-50, FR-51, FR-52, FR-53, FR-54 |
| Lead B - @Pasinduteshan7 | [WR-02 Dashboards (WR-02)](../src/main/java/lk/timbertrack/reporting/wr02_dashboard/README.md) | `feature/wr-02-dashboard` | `src/app/(app)/dashboard` | - | read-only SQL over other modules |
| D01 | [FR-02 User management](../src/main/java/lk/timbertrack/useraccess/fr02_user_management/README.md) | `feature/fr-02-user-management` | `src/modules/user-access/fr-02-user-management` | BR-07, BR-09 | - |
| D01 | [FR-56 Notifications](../src/main/java/lk/timbertrack/admin/fr56_notifications/README.md) | `feature/fr-56-notifications` | `src/modules/audit-admin/fr-56-notifications` | - | - |
| D01 | [WR-03 Global search (WR-03)](../src/main/java/lk/timbertrack/reporting/wr03_search/README.md) | `feature/wr-03-search` | `src/app/(app)/search` | - | read-only SQL over other modules |
| D02 | [FR-03 Audit log](../src/main/java/lk/timbertrack/admin/fr03_audit_log/README.md) | `feature/fr-03-audit-log` | `src/modules/audit-admin/fr-03-audit-log` | BR-09 | - |
| D02 | [FR-57 Master data](../src/main/java/lk/timbertrack/admin/fr57_master_data/README.md) | `feature/fr-57-master-data` | `src/modules/audit-admin/fr-57-master-data` | BR-07, BR-13, BR-15 | - |
| D02 | [FR-58 Backup and system configuration](../src/main/java/lk/timbertrack/admin/fr58_backup_config/README.md) | `feature/fr-58-backup-config` | `src/modules/audit-admin/fr-58-backup-config` | - | - |
| D03 | [FR-04 Company licence](../src/main/java/lk/timbertrack/licence/fr04_company_licence/README.md) | `feature/fr-04-company-licence` | `src/modules/licence-permit/fr-04-company-licence` | BR-06 | - |
| D03 | [FR-05 Felling permit](../src/main/java/lk/timbertrack/licence/fr05_felling_permit/README.md) | `feature/fr-05-felling-permit` | `src/modules/licence-permit/fr-05-felling-permit` | BR-01, BR-06, BR-07 | FR-04 |
| D04 | [FR-06 Quota tracking](../src/main/java/lk/timbertrack/licence/fr06_quota_tracking/README.md) | `feature/fr-06-quota-tracking` | `src/modules/licence-permit/fr-06-quota-tracking` | BR-01, BR-02 | FR-05 |
| D04 | [FR-07 Expiry alerts](../src/main/java/lk/timbertrack/licence/fr07_expiry_alerts/README.md) | `feature/fr-07-expiry-alerts` | `src/modules/licence-permit/fr-07-expiry-alerts` | BR-06 | FR-04, FR-05, FR-08, FR-23, FR-56 |
| D04 | [FR-50 Permit utilisation report](../src/main/java/lk/timbertrack/reporting/fr50_permit_utilization/README.md) | `feature/fr-50-permit-utilization` | `src/modules/reports/fr-50-permit-utilization` | - | read-only SQL over other modules |
| D05 | [FR-08 Transport permit](../src/main/java/lk/timbertrack/licence/fr08_transport_permit/README.md) | `feature/fr-08-transport-permit` | `src/modules/licence-permit/fr-08-transport-permit` | BR-04, BR-06, BR-07 | FR-05 |
| D05 | [FR-09 Permit documents](../src/main/java/lk/timbertrack/licence/fr09_permit_documents/README.md) | `feature/fr-09-permit-documents` | `src/modules/licence-permit/fr-09-permit-documents` | - | - |
| D06 | [FR-10 Site and lot](../src/main/java/lk/timbertrack/site/fr10_site_lot/README.md) | `feature/fr-10-site-lot` | `src/modules/site-tree/fr-10-site-lot` | - | - |
| D06 | [FR-11 Tree survey](../src/main/java/lk/timbertrack/site/fr11_tree_survey/README.md) | `feature/fr-11-tree-survey` | `src/modules/site-tree/fr-11-tree-survey` | BR-02, BR-13 | - |
| D06 | [FR-14 Replanting](../src/main/java/lk/timbertrack/site/fr14_replanting/README.md) | `feature/fr-14-replanting` | `src/modules/site-tree/fr-14-replanting` | - | - |
| D07 | [FR-12 Tree approval](../src/main/java/lk/timbertrack/site/fr12_tree_approval/README.md) | `feature/fr-12-tree-approval` | `src/modules/site-tree/fr-12-tree-approval` | BR-02, BR-07 | FR-11, FR-13 |
| D07 | [FR-13 Protected species](../src/main/java/lk/timbertrack/site/fr13_protected_species/README.md) | `feature/fr-13-protected-species` | `src/modules/site-tree/fr-13-protected-species` | BR-02 | - |
| D08 | [FR-15 Work orders](../src/main/java/lk/timbertrack/felling/fr15_work_orders/README.md) | `feature/fr-15-work-orders` | `src/modules/felling/fr-15-work-orders` | BR-02, BR-06 | FR-05, FR-12, FR-13 |
| D08 | [FR-16 Felled trees](../src/main/java/lk/timbertrack/felling/fr16_felled_trees/README.md) | `feature/fr-16-felled-trees` | `src/modules/felling/fr-16-felled-trees` | BR-01, BR-03, BR-10 | FR-05, FR-06, FR-15 |
| D08 | [FR-51 Felling and production report](../src/main/java/lk/timbertrack/reporting/fr51_felling_production/README.md) | `feature/fr-51-felling-production` | `src/modules/reports/fr-51-felling-production` | BR-14 | read-only SQL over other modules |
| D09 | [FR-17 Log tags](../src/main/java/lk/timbertrack/felling/fr17_log_tags/README.md) | `feature/fr-17-log-tags` | `src/modules/felling/fr-17-log-tags` | BR-03, BR-13, BR-15 | FR-16, FR-57 |
| D09 | [FR-18 Equipment, labour and safety](../src/main/java/lk/timbertrack/felling/fr18_equipment_safety/README.md) | `feature/fr-18-equipment-safety` | `src/modules/felling/fr-18-equipment-safety` | BR-10 | FR-15 |
| D10 | [FR-19 Offline field capture (WR-05)](../src/main/java/lk/timbertrack/felling/fr19_offline_capture/README.md) | `feature/fr-19-offline-capture` | `src/modules/felling/fr-19-offline-capture` | BR-01, BR-03, BR-10 | FR-15, FR-16 |
| D10 | [FR-33 Traceability](../src/main/java/lk/timbertrack/inventory/fr33_traceability/README.md) | `feature/fr-33-traceability` | `src/modules/inventory/fr-33-traceability` | BR-03 | FR-16, FR-17, FR-24 |
| D10 | [FR-54 Traceability audit report](../src/main/java/lk/timbertrack/reporting/fr54_traceability_audit/README.md) | `feature/fr-54-traceability-audit` | `src/modules/reports/fr-54-traceability-audit` | BR-03 | read-only SQL over other modules |
| D11 | [FR-20 Trips](../src/main/java/lk/timbertrack/transport/fr20_trips/README.md) | `feature/fr-20-trips` | `src/modules/transport/fr-20-trips` | BR-04, BR-11 | FR-08, FR-23 |
| D11 | [FR-21 Delivery notes](../src/main/java/lk/timbertrack/transport/fr21_delivery_notes/README.md) | `feature/fr-21-delivery-notes` | `src/modules/transport/fr-21-delivery-notes` | BR-11 | FR-20 |
| D12 | [FR-22 Trip reconciliation](../src/main/java/lk/timbertrack/transport/fr22_reconciliation/README.md) | `feature/fr-22-reconciliation` | `src/modules/transport/fr-22-reconciliation` | BR-07, BR-11 | FR-20, FR-21 |
| D12 | [FR-23 Vehicles and drivers](../src/main/java/lk/timbertrack/transport/fr23_vehicles_drivers/README.md) | `feature/fr-23-vehicles-drivers` | `src/modules/transport/fr-23-vehicles-drivers` | - | - |
| D13 | [FR-24 Log receiving](../src/main/java/lk/timbertrack/sawmill/fr24_log_receiving/README.md) | `feature/fr-24-log-receiving` | `src/modules/sawmill/fr-24-log-receiving` | BR-03, BR-13 | FR-17, FR-20, FR-57 |
| D13 | [FR-25 Processing orders](../src/main/java/lk/timbertrack/sawmill/fr25_processing_orders/README.md) | `feature/fr-25-processing-orders` | `src/modules/sawmill/fr-25-processing-orders` | BR-05 | FR-24, FR-29, FR-31 |
| D14 | [FR-26 Production output](../src/main/java/lk/timbertrack/sawmill/fr26_production_output/README.md) | `feature/fr-26-production-output` | `src/modules/sawmill/fr-26-production-output` | BR-14 | FR-25, FR-31 |
| D14 | [FR-27 Machine usage](../src/main/java/lk/timbertrack/sawmill/fr27_machine_usage/README.md) | `feature/fr-27-machine-usage` | `src/modules/sawmill/fr-27-machine-usage` | - | FR-25 |
| D14 | [FR-28 Quality grading](../src/main/java/lk/timbertrack/sawmill/fr28_quality_grading/README.md) | `feature/fr-28-quality-grading` | `src/modules/sawmill/fr-28-quality-grading` | - | FR-26 |
| D15 | [FR-29 Stock overview](../src/main/java/lk/timbertrack/inventory/fr29_stock_overview/README.md) | `feature/fr-29-stock-overview` | `src/modules/inventory/fr-29-stock-overview` | BR-05 | - |
| D15 | [FR-30 Stock by location](../src/main/java/lk/timbertrack/inventory/fr30_stock_by_location/README.md) | `feature/fr-30-stock-by-location` | `src/modules/inventory/fr-30-stock-by-location` | - | - |
| D15 | [FR-34 Stock valuation](../src/main/java/lk/timbertrack/inventory/fr34_stock_valuation/README.md) | `feature/fr-34-stock-valuation` | `src/modules/inventory/fr-34-stock-valuation` | - | FR-29, FR-31 |
| D15 | [FR-52 Inventory ageing report](../src/main/java/lk/timbertrack/reporting/fr52_inventory_ageing/README.md) | `feature/fr-52-inventory-ageing` | `src/modules/reports/fr-52-inventory-ageing` | - | read-only SQL over other modules |
| D16 | [FR-31 Stock movements and adjustments](../src/main/java/lk/timbertrack/inventory/fr31_stock_movements/README.md) | `feature/fr-31-stock-movements` | `src/modules/inventory/fr-31-stock-movements` | BR-05, BR-07, BR-09 | FR-29 |
| D16 | [FR-32 Stock take and alerts](../src/main/java/lk/timbertrack/inventory/fr32_stock_take_alerts/README.md) | `feature/fr-32-stock-take-alerts` | `src/modules/inventory/fr-32-stock-take-alerts` | BR-07, BR-09 | FR-29, FR-31 |
| D17 | [FR-35 Customers](../src/main/java/lk/timbertrack/sales/fr35_customers/README.md) | `feature/fr-35-customers` | `src/modules/sales/fr-35-customers` | BR-08 | - |
| D17 | [FR-36 Quotations and orders](../src/main/java/lk/timbertrack/sales/fr36_quotations_orders/README.md) | `feature/fr-36-quotations-orders` | `src/modules/sales/fr-36-quotations-orders` | BR-05, BR-07, BR-08 | FR-29, FR-31, FR-35, FR-37, FR-40 |
| D17 | [FR-37 Pricing](../src/main/java/lk/timbertrack/sales/fr37_pricing/README.md) | `feature/fr-37-pricing` | `src/modules/sales/fr-37-pricing` | BR-07 | - |
| D18 | [FR-38 Dispatch](../src/main/java/lk/timbertrack/sales/fr38_dispatch/README.md) | `feature/fr-38-dispatch` | `src/modules/sales/fr-38-dispatch` | BR-05, BR-08 | FR-31, FR-36, FR-40 |
| D18 | [FR-43 Export sales](../src/main/java/lk/timbertrack/sales/fr43_export_sales/README.md) | `feature/fr-43-export-sales` | `src/modules/sales/fr-43-export-sales` | BR-12 | FR-36, FR-38 |
| D18 | [FR-53 Sales and receivables report](../src/main/java/lk/timbertrack/reporting/fr53_sales_receivables/README.md) | `feature/fr-53-sales-receivables` | `src/modules/reports/fr-53-sales-receivables` | - | read-only SQL over other modules |
| D19 | [FR-39 Invoicing and payments](../src/main/java/lk/timbertrack/sales/fr39_invoicing_payments/README.md) | `feature/fr-39-invoicing-payments` | `src/modules/sales/fr-39-invoicing-payments` | BR-07, BR-09 | FR-36, FR-38 |
| D19 | [FR-40 Credit control](../src/main/java/lk/timbertrack/sales/fr40_credit_control/README.md) | `feature/fr-40-credit-control` | `src/modules/sales/fr-40-credit-control` | BR-07, BR-08 | FR-35, FR-39 |
| D20 | [FR-41 Returns and complaints](../src/main/java/lk/timbertrack/sales/fr41_returns_complaints/README.md) | `feature/fr-41-returns-complaints` | `src/modules/sales/fr-41-returns-complaints` | BR-07, BR-09 | FR-38, FR-39 |
| D20 | [FR-42 Customer portal (WR-09)](../src/main/java/lk/timbertrack/sales/fr42_customer_portal/README.md) | `feature/fr-42-customer-portal` | `src/modules/sales/fr-42-customer-portal` | - | FR-35, FR-36, FR-39 |
| D21 | [FR-44 Suppliers and purchase orders](../src/main/java/lk/timbertrack/procurement/fr44_suppliers_purchase_orders/README.md) | `feature/fr-44-suppliers-purchase-orders` | `src/modules/procurement/fr-44-suppliers-purchase-orders` | BR-07 | - |
| D21 | [FR-45 Goods received](../src/main/java/lk/timbertrack/procurement/fr45_goods_received/README.md) | `feature/fr-45-goods-received` | `src/modules/procurement/fr-45-goods-received` | BR-05 | FR-31, FR-44 |
| D21 | [FR-46 Costing](../src/main/java/lk/timbertrack/finance/fr46_costing/README.md) | `feature/fr-46-costing` | `src/modules/finance/fr-46-costing` | BR-07 | FR-25, FR-47 |
| D22 | [FR-47 Wages](../src/main/java/lk/timbertrack/finance/fr47_wages/README.md) | `feature/fr-47-wages` | `src/modules/finance/fr-47-wages` | BR-07, BR-10 | FR-18 |
| D22 | [FR-48 Accounting export](../src/main/java/lk/timbertrack/finance/fr48_accounting_export/README.md) | `feature/fr-48-accounting-export` | `src/modules/finance/fr-48-accounting-export` | BR-07 | FR-39, FR-46, FR-47 |
| D22 | [FR-49 Profitability](../src/main/java/lk/timbertrack/finance/fr49_profitability/README.md) | `feature/fr-49-profitability` | `src/modules/finance/fr-49-profitability` | - | FR-39, FR-46 |

"Needs from" lists the FRs whose **services** you will call. Talk to those owners on Day 2 and agree the method
names (see [recipe 6.5](#65-calling-another-module)).

---

## 3. Before you write code (Day 1 checklist)

- [ ] JDK 17, Git and Docker Desktop (or PostgreSQL 16) installed: [01-getting-started.md](01-getting-started.md)
- [ ] Signed in to GitHub in Git Bash with **your own** account; `git config --global user.name` / `user.email` are yours
- [ ] Two-factor authentication is on for your GitHub account
- [ ] File name extensions are visible in Windows Explorer; VS Code has only allow-listed extensions: [11-vscode-setup.md](11-vscode-setup.md)
- [ ] `git clone`, `cp .env.example .env`, `docker compose -f compose.dev.yml up -d`
- [ ] `./mvnw verify` is green on your machine (first run downloads everything: give it a few minutes)
- [ ] `./mvnw spring-boot:run` starts; http://localhost:8080/swagger-ui.html opens
- [ ] You signed in from Swagger UI (`GET /auth/csrf`, then `POST /auth/login` as `admin@timbertrack.local`)
- [ ] You called one of **your** endpoints from Swagger UI and saw the result
- [ ] You read: [00-team-rules](00-team-rules.md), [02-architecture](02-architecture.md), [03-coding-standards](03-coding-standards.md), [04-api-conventions](04-api-conventions.md), and your package README
- [ ] You opened one issue per FR with the **FR task** template and assigned it to yourself

---

## 4. Understand your package

Every FR package looks the same. Example for FR-36:

```
src/main/java/lk/timbertrack/sales/fr36_quotations_orders/
├── README.md                       your TODO list, endpoints, tables, rules
├── api/
│   ├── QuotationController.java    HTTP only: one call to the service per method
│   ├── SalesOrderController.java
│   └── dto/
│       ├── QuotationRequest.java   what the client may send (validation annotations here)
│       ├── QuotationResponse.java  what the API returns
│       └── QuotationLineRequest.java / ...Response.java   child rows
├── service/
│   ├── QuotationService.java       business logic: hooks, actions, child rows  ← most of your work
│   ├── QuotationMapper.java        entity ⇄ DTO, plain Java
│   └── ...
├── domain/
│   └── Quotation.java              JPA entity = one table row
└── repository/
    └── QuotationRepository.java    Spring Data: findById, findAll(spec, page), your own finders
```

Read it in this order: `README.md` → the entity (which columns exist) → the service (what is done, what is TODO)
→ the controller (which URLs) → the DTOs.

How a generated resource service is built (you only change the marked parts):

```java
@Service
public class SalesOrderService extends CrudService<SalesOrder, SalesOrderRequest, SalesOrderResponse> {

    // FILTERS / SORTS / SEARCH: which query parameters the list endpoint accepts. Add fields if the screen needs them.

    @Override
    protected void beforeCreate(SalesOrder e, SalesOrderRequest r) {
        // TODO(FR-36): checks for a new row          ← yours
    }

    @Override
    protected void beforeUpdate(SalesOrder e, SalesOrderRequest r) {
        // TODO(FR-36): block changes the status does not allow   ← yours
    }

    @Transactional
    public SalesOrderResponse confirm(Long id, ActionRequest body) {
        // TODO(FR-36): call BR-08, BR-05 here before the status changes   ← yours
        return transition(id, body, "confirm", Set.of("DRAFT"), "CONFIRMED", false, e -> { });
    }
}
```

`CrudService` already does: load (404), version check (409), status check (409 `INVALID_STATUS`), BR-07 on approvals,
`approved_by` / `approved_at`, save, audit log. Do not repeat these.

---

## 5. The workflow for one FR

Do these steps for each FR you own. One FR = one issue = one branch = one pull request.

### Step 1: branch

```bash
git checkout main
git pull origin main
git checkout -b feature/fr-36-quotations-orders
```

### Step 2: try what exists

Run the server, open Swagger UI, find the tag of your FR (for example "FR-36 Quotations and orders").
Create a row, list it, update it, call an action. Look at the JSON. Now you know what the frontend will receive.

### Step 3: validation in the request DTOs

Open `api/dto/*Request.java`. Generated annotations follow the database (`@NotBlank` for required text, `@Size`,
`@Digits`, `@PositiveOrZero`). Add what the SRS says on top, for example:

```java
@NotNull(groups = OnCreate.class) @FutureOrPresent LocalDate validUntil,
@DecimalMax("30.00") BigDecimal discountPercent,
```

`groups = OnCreate.class` means "required on POST only". PUT is a partial update: fields that are null are not changed.

### Step 4: the create / update hooks

In `beforeCreate` check everything that must be true for a new row (references exist and are active, dates make
sense, business rules). In `beforeUpdate` block changes the status does not allow, typically "no edits after approval":

```java
@Override
protected void beforeUpdate(SalesOrder e, SalesOrderRequest r) {
    if (!"DRAFT".equals(e.getStatus())) {
        throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Only draft orders can be edited");
    }
}
```

### Step 5: the status actions

Each action already moves the status. Add the business-rule calls where the `TODO` says, **before** `transition(...)`.
See [recipe 6.2](#62-an-action-that-checks-a-business-rule).

### Step 6: the 501 endpoints

Each `NotImplementedYetException` is an endpoint the frontend needs. For each one:

1. Create request/response records in `api/dto` (replace `JsonNode`).
2. Write the service method (`@Transactional`), using your repositories, other modules' services, or read-only SQL.
3. Change the controller method to the new types and add `@Validated` to the body.
4. Write the tests.

Worked examples: [section 7](#7-worked-example-a-a-workflow-endpoint-fr-12-approve-a-tree) (workflow) and
[section 8](#8-worked-example-b-a-report-endpoint-fr-50-permit-utilisation) (report).

### Step 7: database changes (only if you need them)

A new column, table or index is a **new** migration file. See [recipe 6.8](#68-adding-a-column) and [06-database-guide.md](06-database-guide.md).

### Step 8: tests

Add tests in `src/test/java/lk/timbertrack/<module>/<your FR>/`. Use the checklist in [section 10](#10-testing-checklist).

### Step 9: check with the frontend

Run timber-frontend against your server and use the screen of your FR. Fix field names, status values and errors
until the screen works. See [section 11](#11-working-with-the-frontend).

### Step 10: commit, update from main, push, pull request

```bash
./mvnw verify
git add src/main/java/lk/timbertrack/sales/fr36_quotations_orders src/test/java/lk/timbertrack/sales/fr36_quotations_orders
git commit -m "feat(fr-36): confirm order checks credit limit and reserves stock"
git pull origin main
./mvnw verify
git log origin/main..HEAD --format='%an <%ae>%n%B'     # your name only, no AI lines
git push -u origin feature/fr-36-quotations-orders
```

Open the pull request, fill the template, wait for the checks, answer the review. See [section 12](#12-pull-request-checklist).

Small pull requests are reviewed fastest. It is fine (better) to send one PR per day for the same FR:
day 2 hooks, day 3 actions, day 4 the 501 endpoints. Use the same branch name with a suffix
(`feature/fr-36-quotations-orders-actions`) after the first one is merged.

---

## 6. Recipes with code

Recipes 6.1 to 6.6 show the shape of the code. Calls into other FRs (for example `customers.creditOf(...)` or
`stock.reserve(...)`) are examples of service methods you agree with that FR's owner (recipe 6.5); the exact names are yours to choose.
Sections 7 and 8 are complete code that was compiled and tested.

### 6.1 A check in beforeCreate

```java
@Override
protected void beforeCreate(FellingPermit e, FellingPermitRequest r) {
    // BR-06: no new permit under an expired or suspended licence
    CompanyLicenceView licence = licences.requireLicence(e.getLicenceId());       // FR-04 service
    ExpiredLicenceBlockRule.check("Company licence", licence.status(), licence.expiresOn(), CompanyClock.today());
    if (e.getExpiresOn() != null && e.getIssuedOn() != null && e.getExpiresOn().isBefore(e.getIssuedOn())) {
        throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Expiry date must be after the issue date");
    }
}
```

The reference number (`permitNo`, `orderNo` ...) and the "by user" / "at" columns are already filled by the generated code.

### 6.2 An action that checks a business rule

```java
@Transactional
public SalesOrderResponse confirm(Long id, ActionRequest body) {
    SalesOrder order = load(id);
    CustomerCredit credit = customers.creditOf(order.getCustomerId());            // FR-35 service
    CreditLimitRule.check(credit.onHold(), credit.limit(), credit.outstanding(), order.getTotal(),
            creditOverrides.hasApprovedOverride(order.getId()));                  // BR-08
    for (SalesOrderLine line : salesOrderLineRepository.findBySalesOrderIdOrderByIdAsc(id)) {
        stock.reserve(line.getStockItemId(), line.getQuantityM3(), "SALES_ORDER", id);   // FR-29/31 service, BR-05 inside
    }
    return transition(id, body, "confirm", Set.of("DRAFT"), "CONFIRMED", false, e -> { });
}
```

Everything inside one `@Transactional` method: if any rule fails, nothing is saved.

### 6.3 A reason, a timestamp or extra fields on an action

The last argument of `transition` changes the entity before it is saved:

```java
return transition(id, body, "cancel", Set.of("DRAFT", "CONFIRMED"), "CANCELLED", false, e -> {
    e.setCancelReason(body.reason());
    e.setCancelledAt(Instant.now());
});
```

Call `requireReason(body)` first when a reason is mandatory. Need more fields than `version` and `reason`?
Make your own request record (`DispatchRequest(Long version, LocalDate dispatchDate, Long vehicleId)`) and do the
checks yourself, like [worked example A](#7-worked-example-a-a-workflow-endpoint-fr-12-approve-a-tree).

### 6.4 A child row with a check

```java
@Transactional
public QuotationLineResponse addQuotationLine(Long id, QuotationLineRequest request) {
    Quotation quotation = load(id);
    if (!"DRAFT".equals(quotation.getStatus())) {
        throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Lines can only be added to a draft quotation");
    }
    // ... generated code continues: map, set the parent id, save, audit
}
```

### 6.5 Calling another module

You may use your **own module's** repositories (FR-12 may use FR-11's `TreeRepository`: both are in `site`).
For another module, call its **service**. If the method you need does not exist, ask the owner to add a small public
method and return a record, not the entity:

```java
// in inventory/fr29_stock_overview/service/StockItemService.java (owner: FR-29)
/** For other modules: available m3 of one item (BR-05). */
@Transactional(readOnly = true)
public BigDecimal availableM3(Long stockItemId) {
    StockItem item = load(stockItemId);
    return StockAvailabilityRule.available(item.getOnHandM3(), item.getReservedM3());
}
```

```java
// in your service
public DispatchService(..., StockItemService stockItems) { ... }
BigDecimal available = stockItems.availableM3(line.getStockItemId());
```

Until the other FR is merged, agree the signature and write the method with a simple body yourself in **their**
package in a separate small PR that they approve. The architecture test fails if you inject another module's repository.

### 6.6 Two requests at the same time (stock, quotas)

When two users could take the same stock or quota at once, lock the row while you check and update it.
Add a finder to the repository of **your** module:

```java
public interface StockItemRepository extends BaseRepository<StockItem> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from StockItem s where s.id = :id")
    Optional<StockItem> lockById(@Param("id") Long id);
}
```

Then: lock → `StockAvailabilityRule.check(...)` → change → save, all in one `@Transactional` method. The database CHECK
constraints (BR-01, BR-05) are the last safety net: they stop wrong numbers even if a check is missing.

### 6.7 Reports, searches and exports (read-only SQL)

Use `JdbcTemplate` with `?` parameters, a fixed SQL text, paging, and a record per row. Full tested code in
[worked example B](#8-worked-example-b-a-report-endpoint-fr-50-permit-utilisation).

- Filters from the request are always parameters (`p.status = ?`), never glued into the SQL string.
- Sort: map the allowed sort names to fixed SQL (`Map.of("expiresOn", "p.expires_on")`); reject anything else.
- CSV export: same query without paging (limit 10 000), write with `text/csv` and `Content-Disposition: attachment`.
- PDF: OpenPDF (`com.lowagie.text.Document`) is on the classpath.

### 6.8 Adding a column

```sql
-- src/main/resources/db/migration/V2026_12_15_1130__fr36_order_delivery_note.sql
ALTER TABLE sales.sales_orders ADD COLUMN delivery_note text;
```

Then add `private String deliveryNote;` with `@Column(name = "delivery_note")` and getter/setter to the entity,
`@Size(max = 4000) String deliveryNote` to the request record, `String deliveryNote` to the response record, and one line
each in the mapper's `toResponse` and `apply`. Run `./mvnw verify`.

### 6.9 Files (photos, scanned documents)

The client uploads with `POST /api/v1/files` (multipart) and gets an `id`. Your request DTO takes `Long fileId`;
check it exists with `FileStorageService.get(fileId)` (404 if not). Do not accept file bytes in your own endpoints.

### 6.10 Scheduled jobs (FR-07, FR-55)

The job class exists in your `service/` folder with `@Scheduled` and ShedLock. Put the work in a service method with
`@Transactional`, call it from `run()`, and make it safe to run twice (use `ON CONFLICT DO NOTHING` or check before insert).
Test the service method directly; jobs are turned off in tests (`timbertrack.jobs.enabled=false`).

### 6.11 Errors

```java
throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Only approved quotations can be sent");   // 409
throw new NotFoundException("sales.customers", customerId);                                          // 404
SomeRule.check(...);   // throws BusinessRuleViolation with the BR code (422 / 403 / 409)
```

Messages are shown to the user: short, plain, no class names. All codes: [05-error-codes.md](05-error-codes.md).

---

## 7. Worked example A: a workflow endpoint (FR-12 approve a tree)

Today `POST /api/v1/site-tree/tree-approvals/{treeId}/approve` returns 501. Here is the finished version. This exact code
was compiled and its tests passed against the real database when this guide was written. FR-12's developer can use it as is.

**1. Request and response records** in `site/fr12_tree_approval/api/dto/`:

```java
package lk.timbertrack.site.fr12_tree_approval.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body for approving or rejecting one tree.
 * version: the tree version the user saw. reason: required for reject. approvalRef: required for protected species (BR-02).
 */
public record TreeDecisionRequest(
        @NotNull Long version,
        @Size(max = 1000) String reason,
        @Size(max = 255) String approvalRef) {
}
```

```java
package lk.timbertrack.site.fr12_tree_approval.api.dto;

/** Result of an approve or reject: the tree's new status and version, and the id of the new approval event. */
public record TreeDecisionResponse(Long treeId, String status, Long version, Long eventId) {
}
```

**2. The service** `site/fr12_tree_approval/service/TreeApprovalExtrasService.java` (the `approve` method replaces the
501 version; `reject` and `bulkApprove` are still to do):

```java
package lk.timbertrack.site.fr12_tree_approval.service;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.Map;
import lk.timbertrack.businessrules.br02_protected_species.ProtectedSpeciesRule;
import lk.timbertrack.businessrules.br07_maker_checker.MakerCheckerRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.NotImplementedYetException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.site.fr11_tree_survey.domain.Tree;
import lk.timbertrack.site.fr11_tree_survey.repository.TreeRepository;
import lk.timbertrack.site.fr12_tree_approval.api.dto.TreeDecisionRequest;
import lk.timbertrack.site.fr12_tree_approval.api.dto.TreeDecisionResponse;
import lk.timbertrack.site.fr12_tree_approval.domain.TreeApprovalEvent;
import lk.timbertrack.site.fr12_tree_approval.repository.TreeApprovalEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-12 Tree approval: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-12 developer. Read README.md in this folder first.
 */
@Service
public class TreeApprovalExtrasService {

    private final TreeRepository trees;
    private final TreeApprovalEventRepository events;
    private final AuditService audit;

    public TreeApprovalExtrasService(TreeRepository trees, TreeApprovalEventRepository events, AuditService audit) {
        this.trees = trees;
        this.events = events;
        this.audit = audit;
    }

    /**
     * Approves a surveyed tree for felling: PENDING_APPROVAL -> APPROVED, plus one tree_approval_events row.
     * Business rules: BR-07 (the surveyor cannot approve), BR-02 (protected trees need an approval reference).
     */
    @Transactional
    public TreeDecisionResponse approve(Long treeId, TreeDecisionRequest request) {
        // 1. load and check what the user saw
        Tree tree = trees.findById(treeId).orElseThrow(() -> new NotFoundException("site.trees", treeId));
        if (!request.version().equals(tree.getVersion())) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT, "This tree was changed by someone else. Reload it and try again.");
        }
        if (!"PENDING_APPROVAL".equals(tree.getStatus())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Only trees waiting for approval can be approved (status is "
                    + tree.getStatus() + ")");
        }
        // 2. business rules, before anything changes
        Long me = CurrentUser.requireId();
        MakerCheckerRule.check(tree.getCreatedBy(), me);
        ProtectedSpeciesRule.check(Boolean.TRUE.equals(tree.getIsProtected()), request.approvalRef());
        // 3. change and save
        tree.setStatus("APPROVED");
        tree = trees.saveAndFlush(tree);
        TreeApprovalEvent event = new TreeApprovalEvent();
        event.setTreeId(treeId);
        event.setAction("APPROVE");
        event.setReason(request.approvalRef());
        event.setByUser(me);
        event.setAt(Instant.now());
        event = events.saveAndFlush(event);
        // 4. audit log, then the response DTO
        audit.record("APPROVE", "site.trees", treeId, Map.of("status", "PENDING_APPROVAL"), Map.of("status", "APPROVED"));
        return new TreeDecisionResponse(tree.getId(), tree.getStatus(), tree.getVersion(), event.getId());
    }

    /**
     * POST /site-tree/tree-approvals/{treeId}/reject
     * Reject a tree with a reason and insert a tree_approval_events row.
     * TODO(FR-12): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode reject(Long treeId, JsonNode body) {
        throw new NotImplementedYetException("FR-12", "POST /site-tree/tree-approvals/{treeId}/reject");
    }

    /**
     * POST /site-tree/tree-approvals/bulk-approve
     * Approve many trees in one request (list of tree ids and versions).
     * TODO(FR-12): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode bulkApprove(JsonNode body) {
        throw new NotImplementedYetException("FR-12", "POST /site-tree/tree-approvals/bulk-approve");
    }
}
```

Note the order: load → check version and status → business rules → change → save → audit → response.

**3. The controller method** in `api/TreeApprovalExtrasController.java` changes to the new types:

```java
@PostMapping("/site-tree/tree-approvals/{treeId}/approve")
@RequirePermission(area = Area.TREES_FELLING, action = Action.APPROVE)
@Operation(summary = "Approve a surveyed tree for felling")
public TreeDecisionResponse approve(@PathVariable Long treeId, @Validated @RequestBody TreeDecisionRequest request) {
    return service.approve(treeId, request);
}
```

(plus imports for `TreeDecisionRequest`, `TreeDecisionResponse` and `org.springframework.validation.annotation.Validated`).

**4. The tests** `src/test/java/lk/timbertrack/site/fr12_tree_approval/TreeApprovalApiTest.java`: the happy path, BR-07,
BR-02 and a role without permission:

```java
package lk.timbertrack.site.fr12_tree_approval;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseProvider;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseType;
import java.util.UUID;
import lk.timbertrack.core.security.AppUserDetails;
import lk.timbertrack.core.security.AppUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(type = DatabaseType.POSTGRES, provider = DatabaseProvider.ZONKY)
@ActiveProfiles("test")
class TreeApprovalApiTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    PasswordEncoder passwordEncoder;
    @Autowired
    AppUserDetailsService userDetails;

    /** A real user with a role from the seed data (ADMIN, MANAGER, FOREST_OFFICER, AUDITOR ...). */
    private AppUserDetails userWithRole(String email, String roleCode) {
        Long id = jdbc.queryForObject("""
                INSERT INTO auth.users (email, full_name, password_hash, status, mfa_required)
                VALUES (?, 'Test user', ?, 'ACTIVE', false)
                ON CONFLICT (email) DO UPDATE SET full_name = EXCLUDED.full_name RETURNING id
                """, Long.class, email, passwordEncoder.encode("Password-2026"));
        jdbc.update("INSERT INTO auth.user_roles (user_id, role_id) SELECT ?, id FROM auth.roles WHERE code = ? "
                + "ON CONFLICT DO NOTHING", id, roleCode);
        return (AppUserDetails) userDetails.loadUserByUsername(email);
    }

    /** A tree waiting for approval, created by the given user. Unique codes so tests never clash. */
    private Long pendingTree(Long createdBy, boolean isProtected) {
        String key = UUID.randomUUID().toString().substring(0, 8);
        Long siteId = jdbc.queryForObject("INSERT INTO site.sites (site_code, name, status) VALUES (?, 'Test site', 'ACTIVE') RETURNING id",
                Long.class, "S-" + key);
        Long lotId = jdbc.queryForObject("INSERT INTO site.lots (site_id, lot_no) VALUES (?, ?) RETURNING id", Long.class, siteId, "L-" + key);
        return jdbc.queryForObject("""
                INSERT INTO site.trees (tag_no, lot_id, is_protected, status, created_by)
                VALUES (?, ?, ?, 'PENDING_APPROVAL', ?) RETURNING id
                """, Long.class, "T-" + key, lotId, isProtected, createdBy);
    }

    @Test
    void managerApprovesTreeFromSurveyor() throws Exception {
        AppUserDetails surveyor = userWithRole("surveyor@test.local", "FOREST_OFFICER");
        AppUserDetails manager = userWithRole("manager@test.local", "MANAGER");
        Long treeId = pendingTree(surveyor.getId(), false);

        mvc.perform(post("/api/v1/site-tree/tree-approvals/{treeId}/approve", treeId).with(user(manager)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"version\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.version").value(1));
    }

    @Test
    void surveyorCannotApproveOwnTree() throws Exception {
        AppUserDetails admin = userWithRole("admin-maker@test.local", "ADMIN");
        Long treeId = pendingTree(admin.getId(), false);

        mvc.perform(post("/api/v1/site-tree/tree-approvals/{treeId}/approve", treeId).with(user(admin)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"version\":0}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SELF_APPROVAL_NOT_ALLOWED"));
    }

    @Test
    void protectedTreeNeedsApprovalReference() throws Exception {
        AppUserDetails surveyor = userWithRole("surveyor2@test.local", "FOREST_OFFICER");
        AppUserDetails manager = userWithRole("manager2@test.local", "MANAGER");
        Long treeId = pendingTree(surveyor.getId(), true);

        mvc.perform(post("/api/v1/site-tree/tree-approvals/{treeId}/approve", treeId).with(user(manager)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"version\":0}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PROTECTED_SPECIES_BLOCKED"));
    }

    @Test
    void auditorCannotApprove() throws Exception {
        AppUserDetails surveyor = userWithRole("surveyor3@test.local", "FOREST_OFFICER");
        AppUserDetails auditor = userWithRole("auditor@test.local", "AUDITOR");
        Long treeId = pendingTree(surveyor.getId(), false);

        mvc.perform(post("/api/v1/site-tree/tree-approvals/{treeId}/approve", treeId).with(user(auditor)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"version\":0}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }
}
```

---

## 8. Worked example B: a report endpoint (FR-50 permit utilisation)

Today `GET /api/v1/reports/permit-utilization` returns 501. The finished version below is paged, filtered by status,
uses only `?` parameters, and was tested against the real database. The same pattern fits FR-50 to FR-55, WR-02,
WR-03 and every "search" or "list" endpoint that joins several tables.

**1. One record per row** `reporting/fr50_permit_utilization/api/dto/PermitUtilizationRow.java`:

```java
package lk.timbertrack.reporting.fr50_permit_utilization.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One line of the permit utilisation report: one permit and one species. */
public record PermitUtilizationRow(
        String permitNo,
        String status,
        LocalDate expiresOn,
        String species,
        Integer quotaTrees,
        Integer usedTrees,
        BigDecimal quotaM3,
        BigDecimal usedM3,
        BigDecimal usedPercent) {
}
```

**2. The service** `reporting/fr50_permit_utilization/service/PermitUtilizationService.java`:

```java
package lk.timbertrack.reporting.fr50_permit_utilization.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.reporting.fr50_permit_utilization.api.dto.PermitUtilizationRow;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-50 Permit utilisation report: quota allowed vs. used per permit and species (read-only SQL). */
@Service
public class PermitUtilizationService {

    // Fixed SQL text only. Values from the request are always "?" parameters, never glued into the string.
    private static final String FROM = """
            FROM licence.felling_permits p
            JOIN licence.permit_species_quotas q ON q.permit_id = p.id
            JOIN admin.species s ON s.id = q.species_id
            WHERE (CAST(? AS text) IS NULL OR p.status = ?)
            """;

    private final JdbcTemplate jdbc;

    public PermitUtilizationService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** One page of the report, optionally only permits with the given status. */
    @Transactional(readOnly = true)
    public PageResponse<PermitUtilizationRow> report(PageQuery page, String status) {
        Long total = jdbc.queryForObject("SELECT count(*) " + FROM, Long.class, status, status);
        List<PermitUtilizationRow> rows = jdbc.query("""
                SELECT p.permit_no, p.status, p.expires_on, s.common_name,
                       q.quota_trees, q.used_trees, q.quota_m3, q.used_m3,
                       CASE WHEN q.quota_m3 > 0 THEN round(q.used_m3 * 100 / q.quota_m3, 1) END AS used_percent
                """ + FROM + " ORDER BY p.expires_on, p.permit_no, s.common_name LIMIT ? OFFSET ?",
                (rs, i) -> new PermitUtilizationRow(
                        rs.getString("permit_no"),
                        rs.getString("status"),
                        rs.getObject("expires_on", LocalDate.class),
                        rs.getString("common_name"),
                        rs.getObject("quota_trees", Integer.class),
                        rs.getObject("used_trees", Integer.class),
                        rs.getBigDecimal("quota_m3"),
                        rs.getBigDecimal("used_m3"),
                        rs.getObject("used_percent", BigDecimal.class)),
                status, status, page.size(), (long) page.pageIndex() * page.size());
        return new PageResponse<>(rows, page.pageNumber(), page.size(), total == null ? 0 : total);
    }
}
```

**3. The controller** `reporting/fr50_permit_utilization/api/PermitUtilizationController.java`:

```java
package lk.timbertrack.reporting.fr50_permit_utilization.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.reporting.fr50_permit_utilization.api.dto.PermitUtilizationRow;
import lk.timbertrack.reporting.fr50_permit_utilization.service.PermitUtilizationService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-50 Permit utilisation report. */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-50 Permit utilisation report")
public class PermitUtilizationController {

    private final PermitUtilizationService service;

    public PermitUtilizationController(PermitUtilizationService service) {
        this.service = service;
    }

    @GetMapping("/reports/permit-utilization")
    @RequirePermission(area = Area.REPORTS, action = Action.READ)
    @Operation(summary = "Quota allowed vs. used per permit and species")
    public PageResponse<PermitUtilizationRow> report(@ParameterObject PageQuery page, @RequestParam(required = false) String status) {
        return service.report(page, status);
    }
}
```

**4. The test** `src/test/java/lk/timbertrack/reporting/fr50_permit_utilization/PermitUtilizationApiTest.java`:

```java
package lk.timbertrack.reporting.fr50_permit_utilization;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseProvider;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseType;
import java.util.UUID;
import lk.timbertrack.core.security.AppUserDetails;
import lk.timbertrack.core.security.AppUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(type = DatabaseType.POSTGRES, provider = DatabaseProvider.ZONKY)
@ActiveProfiles("test")
class PermitUtilizationApiTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    PasswordEncoder passwordEncoder;
    @Autowired
    AppUserDetailsService userDetails;

    private AppUserDetails userWithRole(String email, String roleCode) {
        Long id = jdbc.queryForObject("""
                INSERT INTO auth.users (email, full_name, password_hash, status, mfa_required)
                VALUES (?, 'Test user', ?, 'ACTIVE', false)
                ON CONFLICT (email) DO UPDATE SET full_name = EXCLUDED.full_name RETURNING id
                """, Long.class, email, passwordEncoder.encode("Password-2026"));
        jdbc.update("INSERT INTO auth.user_roles (user_id, role_id) SELECT ?, id FROM auth.roles WHERE code = ? "
                + "ON CONFLICT DO NOTHING", id, roleCode);
        return (AppUserDetails) userDetails.loadUserByUsername(email);
    }

    @Test
    void showsUsedPercentPerSpecies() throws Exception {
        String key = UUID.randomUUID().toString().substring(0, 8);
        Long licenceId = jdbc.queryForObject("INSERT INTO licence.company_licences (licence_no, status) VALUES (?, 'ACTIVE') RETURNING id",
                Long.class, "LIC-" + key);
        Long permitId = jdbc.queryForObject(
                "INSERT INTO licence.felling_permits (permit_no, licence_id, status) VALUES (?, ?, 'SUSPENDED') RETURNING id",
                Long.class, "FP-" + key, licenceId);
        jdbc.update("""
                INSERT INTO licence.permit_species_quotas (permit_id, species_id, quota_m3, used_m3)
                SELECT ?, id, 10.000, 2.500 FROM admin.species WHERE code = 'TEAK'
                """, permitId);

        mvc.perform(get("/api/v1/reports/permit-utilization").param("status", "SUSPENDED").with(user(userWithRole("auditor-r@test.local", "AUDITOR"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].permitNo").value("FP-" + key))
                .andExpect(jsonPath("$.items[0].usedPercent").value(25.0));
    }
}
```

The SRS also asks for `format=csv|pdf`: add a second endpoint (or a `format` parameter) that runs the same query
without paging and writes CSV or PDF.

---

## 9. Notes for each module

**useraccess (FR-01, FR-02).** Sign-in, sessions, password change already work. FR-01 adds forgot/reset password
(store only the SHA-256 of the token, 30 minutes, single use, same answer whether the e-mail exists or not) and TOTP MFA.
FR-02: an admin cannot deactivate or remove the ADMIN role from themselves; at least one active ADMIN must remain.

**admin (FR-03, FR-56, FR-57, FR-58).** The audit log is written by `AuditService` only; FR-03 reads and exports it.
FR-56 rows always belong to `CurrentUser` (already scoped). FR-57: approving volume settings must retire the previous
APPROVED row in the same transaction (BR-13); species codes are unique. FR-58: backups run `pg_dump` (the only place
allowed to start a program, admin review needed).

**licence (FR-04 to FR-09).** BR-06 everywhere: nothing new under an expired or suspended licence/permit. FR-05 owns
the quotas used by BR-01 (FR-06, FR-16, FR-19 update `used_trees` / `used_m3` through FR-05/06 services, with a row lock).
FR-07's job creates each alert once (`ON CONFLICT DO NOTHING`). FR-08 transport permits are checked by FR-20 (BR-04).

**site (FR-10 to FR-14).** Trees start as `PENDING_APPROVAL`; FR-12 approves (example above). Protected species
(FR-13) block approval and felling without an approval reference (BR-02). Volumes always through `VolumeCalculator` (BR-13).

**felling (FR-15 to FR-19).** Work orders need an ACTIVE permit (BR-06) and approved trees. Felled trees use up quota
(BR-01) and must be entered within the deadline (BR-10). Logs link to a felled tree (BR-03). FR-19 offline sync must be
idempotent on `client_uuid` and send conflicts back instead of overwriting.

**transport (FR-20 to FR-23).** Departing a trip needs a valid transport permit with m³ left (BR-04), an ACTIVE vehicle
and an ON_DUTY driver. Arrival compares received with dispatched m³ (BR-11); outside tolerance opens a reconciliation (FR-22).

**sawmill (FR-24 to FR-28).** Received logs must be traceable (BR-03) and measured with the approved formula (BR-13).
Processing consumes logs from stock (BR-05). Output + wastage must match input within tolerance (BR-14).

**inventory (FR-29 to FR-34).** Stock only changes through `stock_movements` (append-only) plus the matching update of
`stock_items` in the same transaction, with a row lock (BR-05). Corrections are adjustments with approval (BR-07, BR-09),
never edits of old movements.

**sales (FR-35 to FR-43).** Credit limit and hold (BR-08) on confirm and dispatch. Stock reservation on confirm, release
on cancel. Invoices are never deleted: VOID with a reason (BR-09). Export orders need all required documents VERIFIED
before dispatch (BR-12). The customer portal (FR-42) only ever shows the signed-in customer's own data
(`CurrentUser.get().map(AppUserDetails::getCustomerId)`).

**procurement (FR-44, FR-45).** Purchase orders need approval (BR-07). Goods received add stock through FR-31's service
and cannot receive more than ordered.

**finance (FR-46 to FR-49).** Money in `numeric(14,2)` / `BigDecimal`, rounding `HALF_UP` at the end only. Wage records
are unique per worker and week; approved records are locked (BR-07). Accounting exports are generated from posted data
only and never change it.

**reporting (FR-50 to FR-55, WR-02, WR-03).** Read-only SQL (worked example B). No writes, except FR-55 schedules and runs.
Keep every query paged or limited and add an index in a new migration if a report is slow.

---

## 10. Testing checklist

For every endpoint you finish:

- [ ] happy path: status code and the important fields
- [ ] a required field missing → 400 `VALIDATION_FAILED` with `fieldErrors`
- [ ] a role without the permission → 403 `FORBIDDEN` (use `AUDITOR` for "read only")
- [ ] each business rule the endpoint checks → its code (422, or 403 for BR-07)
- [ ] the action in a wrong status → 409 `INVALID_STATUS`
- [ ] a stale `version` → 409 `VERSION_CONFLICT`
- [ ] for lists: a filter and the paging fields (`totalItems`)

Copy the class annotations and the `userWithRole` helper from the worked examples. Create your own data with unique
values (`UUID`), never expect a table to be empty, and never depend on the order other tests run in.
More: [08-testing.md](08-testing.md).

---

## 11. Working with the frontend

- The frontend for your FR is in `src/modules/<module>/fr-NN-...` of timber-frontend (folder in your package README).
  Its `types` file is the contract: JSON field names (camelCase) and status values must match **exactly**.
- If the screen needs a field the API does not return, add it to the response record and mapper (and a migration
  if the column does not exist). If the API and the screen disagree on a name, agree with the frontend developer
  and change one side in both repos.
- The frontend sends `credentials: 'include'` and the `X-XSRF-TOKEN` header; it calls `GET /auth/csrf` once at start.
  `TT_CORS_ALLOWED_ORIGINS` in your `.env` must contain `http://localhost:3000`.
- Error screens use `code` and `message` from `ApiError`. Keep messages short and readable for end users.

---

## 12. Pull request checklist

Before you click "Create pull request":

- [ ] Branch name `feature/fr-NN-short-name`, title `feat(fr-NN): what you did`
- [ ] `git pull origin main` done, then `./mvnw verify` green
- [ ] Only your FR package, your tests and new migration files changed (`git diff --stat origin/main`)
- [ ] No `TODO(FR-NN)` left for the parts this PR claims to finish; your package README ticks updated
- [ ] Tests for every endpoint you changed
- [ ] No `.env`, secrets, `target/`, editor folders, `CLAUDE.md` / `AGENTS.md`
- [ ] Commit author is you; no `Co-Authored-By` or "Generated with" lines
- [ ] The template is filled: what, `Closes #issue`, package, migration name, how you tested

After review comments: push new commits on the same branch (do not open a new PR), answer every comment, then resolve it.
The admin squash-merges.

---

## 13. Common mistakes and how to fix them

| Symptom | Cause | Fix |
| --- | --- | --- |
| `ArchitectureTest` fails: "api ... depends on ... repository" | controller uses a repository | move the code to the service |
| `ArchitectureTest` fails: "other modules must use the X services" | you injected another module's repository | call that module's service ([6.5](#65-calling-another-module)) |
| 409 `VERSION_CONFLICT` in your test | you sent an old `version` | read the `version` from the last response |
| 409 `DATA_CONFLICT` | unique value taken, or a CHECK failed (status value, quota, stock) | read the server log line with the `traceId` |
| 403 `CSRF_INVALID` in a test | missing `.with(csrf())` on POST/PUT | add it |
| 401 in a test | missing `.with(user(...))` | add a user with `userWithRole` |
| `LazyInitializationException` | an entity relationship loaded outside a transaction | keep foreign keys as `Long` ids; load with the repository inside `@Transactional` |
| `Migration checksum mismatch` | an applied migration was edited | undo the edit; put the change in a new migration |
| Two PRs with the same migration version | both picked the same time | the later one renames its file to a newer time |
| 500 `INTERNAL_ERROR` | an exception you did not expect | check the server log for the `traceId`; throw an `ApiException` with a clear message instead |
| `NOT_IMPLEMENTED` 501 still returned | the old method still throws | remove `throw new NotImplementedYetException(...)` after you build it |

---

## 14. Getting help

1. Search your package README, this guide and the docs.
2. Look at how a similar FR solved it (the worked examples, `ApplicationIntegrationTest`).
3. Ask in the team chat with: FR number, endpoint, what you sent, the response body with `traceId`, and what you expected.
4. Still blocked after 30 minutes: tag a lead (@chathuka55 or @Pasinduteshan7).

Never paste passwords, cookies or `.env` content into the chat or an issue.
