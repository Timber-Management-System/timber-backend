# Team plan: one week, 24 developers

Week: **Monday 14 December to Sunday 20 December 2026**. Admins/leads: @chathuka55 and @Pasinduteshan7.
Write your GitHub username in the table in your first pull request (`docs(team): add my name`), or ask an admin to.

The skeleton is already complete: every table, entity, repository, DTO, CRUD endpoint, status action, the
security, and the business-rule classes run today. Each developer finishes the TODOs in their FR packages.

## Who does what

| Slot | GitHub | FRs | Area |
| --- | --- | --- | --- |
| Lead A - @chathuka55 | @chathuka55 | FR-01 Authentication and roles | Platform core, security, sign-in. Reviews every PR with Lead B. |
| Lead B - @Pasinduteshan7 | @Pasinduteshan7 | FR-55 Export and scheduled reports<br>WR-02 Dashboards (WR-02) | Database, migrations, CI, deployment. Reviews every PR with Lead A. |
| D01 | @________ | FR-02 User management<br>FR-56 Notifications<br>WR-03 Global search (WR-03) | useraccess, admin, reporting |
| D02 | @________ | FR-03 Audit log<br>FR-57 Master data<br>FR-58 Backup and system configuration | admin |
| D03 | @________ | FR-04 Company licence<br>FR-05 Felling permit | licence |
| D04 | @________ | FR-06 Quota tracking<br>FR-07 Expiry alerts<br>FR-50 Permit utilisation report | licence, reporting |
| D05 | @________ | FR-08 Transport permit<br>FR-09 Permit documents | licence |
| D06 | @________ | FR-10 Site and lot<br>FR-11 Tree survey<br>FR-14 Replanting | site |
| D07 | @________ | FR-12 Tree approval<br>FR-13 Protected species | site |
| D08 | @________ | FR-15 Work orders<br>FR-16 Felled trees<br>FR-51 Felling and production report | felling, reporting |
| D09 | @________ | FR-17 Log tags<br>FR-18 Equipment, labour and safety | felling |
| D10 | @________ | FR-19 Offline field capture (WR-05)<br>FR-33 Traceability<br>FR-54 Traceability audit report | felling, inventory, reporting |
| D11 | @________ | FR-20 Trips<br>FR-21 Delivery notes | transport |
| D12 | @________ | FR-22 Trip reconciliation<br>FR-23 Vehicles and drivers | transport |
| D13 | @________ | FR-24 Log receiving<br>FR-25 Processing orders | sawmill |
| D14 | @________ | FR-26 Production output<br>FR-27 Machine usage<br>FR-28 Quality grading | sawmill |
| D15 | @________ | FR-29 Stock overview<br>FR-30 Stock by location<br>FR-34 Stock valuation<br>FR-52 Inventory ageing report | inventory, reporting |
| D16 | @________ | FR-31 Stock movements and adjustments<br>FR-32 Stock take and alerts | inventory |
| D17 | @________ | FR-35 Customers<br>FR-36 Quotations and orders<br>FR-37 Pricing | sales |
| D18 | @________ | FR-38 Dispatch<br>FR-43 Export sales<br>FR-53 Sales and receivables report | sales, reporting |
| D19 | @________ | FR-39 Invoicing and payments<br>FR-40 Credit control | sales |
| D20 | @________ | FR-41 Returns and complaints<br>FR-42 Customer portal (WR-09) | sales |
| D21 | @________ | FR-44 Suppliers and purchase orders<br>FR-45 Goods received<br>FR-46 Costing | procurement, finance |
| D22 | @________ | FR-47 Wages<br>FR-48 Accounting export<br>FR-49 Profitability | finance |

## Day by day

| Day | Date | Everyone | Leads |
| --- | --- | --- | --- |
| 1 | Mon 14 Dec | Install, clone, `./mvnw verify`, run the server, sign in from Swagger UI. Read docs 00 to 04 and your package README. Open your issues. | Kick-off, check every developer can run the server, enable rulesets and CodeQL |
| 2 | Tue 15 Dec | `beforeCreate` / `beforeUpdate` checks and validation for your resources. First PR (small) by the end of the day. | Review PRs within 2 hours, merge daily |
| 3 | Wed 16 Dec | Status actions: call the business rules, add the TODO checks. Tests for each action. | Review, help with cross-module services |
| 4 | Thu 17 Dec | The 501 endpoints: reports, searches, exports, imports, jobs. Replace `JsonNode` with DTO records. | Deploy `main` to the Render test server |
| 5 | Fri 18 Dec | Connect the frontend screens to your endpoints; fix field names and status values to match. | Test end to end on Render with the frontend |
| 6 | Sat 19 Dec | Bug fixing from testing. No new features. More tests. | Bug triage, performance check |
| 7 | Sun 20 Dec | Code freeze at 12:00. Final fixes only with admin approval. | Production deploy to the Hostinger VPS, smoke test |

## Dependencies between FRs

Some FRs need another FR's service. Agree the method name early (Day 2) and add a simple version first.

| FR | Needs from |
| --- | --- |
| FR-05 Felling permit | FR-04 licence status (BR-06) |
| FR-06 Quota tracking, FR-16 Felled trees | FR-05 permit quotas (BR-01) |
| FR-08 Transport permit, FR-20 Trips | FR-05 permit, FR-23 vehicles and drivers (BR-04) |
| FR-12 Tree approval, FR-15 Work orders | FR-13 protected species (BR-02) |
| FR-17 Log tags, FR-24 Log receiving | FR-16 felled trees (BR-03), FR-57 volume settings (BR-13) |
| FR-25, FR-31, FR-36, FR-38, FR-45 | FR-29 / FR-31 stock items and movements (BR-05) |
| FR-36 Orders, FR-38 Dispatch | FR-35 customers and FR-40 credit (BR-08) |
| FR-39 Invoicing | FR-36 orders, FR-38 dispatch |
| FR-50 ... FR-55, WR-02, WR-03 | read-only SQL over the other modules' tables |

## Daily routine

- 09:30 stand-up in the team chat: yesterday, today, blocked.
- Push at least once a day. A PR older than one day without activity gets a reminder.
- Leads review within 2 hours during the day. Squash-merge when green and approved.
