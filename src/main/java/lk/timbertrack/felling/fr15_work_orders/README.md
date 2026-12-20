# FR-15 Work orders

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/felling/fr15_work_orders` |
| Frontend folder | `src/modules/felling/fr-15-work-orders` in timber-frontend |
| Permission area | `TREES_FELLING` |
| Screen | S-04.1 Felling work orders |

A work order says which felling team fells which lot, on what date, with what equipment, how many trees, and who
coordinates it. It goes PLANNED → IN_PROGRESS (start) → COMPLETED, or is CANCELLED with a reason. Nothing is deleted
(BR-09); every change is kept in the order's history and in the audit log.

## Endpoints

| Method | Path | Permission | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/felling/work-orders | READ | Paged list, newest scheduled date first. Filters: `q`, `status`, `teamId`, `siteLotId`, `from`, `to` |
| GET | /api/v1/felling/work-orders/form-options | READ | Open lots with their current permit (`ready` = BR-06 passes), active teams, coordinators, equipment |
| GET | /api/v1/felling/work-orders/{id} | READ | One order with equipment and history |
| POST | /api/v1/felling/work-orders | CREATE | Plan an order |
| PUT | /api/v1/felling/work-orders/{id} | UPDATE | Change a PLANNED or IN_PROGRESS order (send `version`) |
| POST | /api/v1/felling/work-orders/{id}/start | UPDATE | PLANNED → IN_PROGRESS, optional `note` |
| POST | /api/v1/felling/work-orders/{id}/complete | UPDATE | IN_PROGRESS → COMPLETED, optional `note` |
| POST | /api/v1/felling/work-orders/{id}/cancel | APPROVE | PLANNED / IN_PROGRESS → CANCELLED, `note` = reason (10+ characters) |
| GET | /api/v1/felling/work-orders/{id}/trees | READ | Trees on the order |
| POST | /api/v1/felling/work-orders/{id}/trees | UPDATE | Put an approved tree of the lot on the order: `{ "treeId": "<tag or id>" }` |
| GET | /api/v1/felling/teams | READ | Active teams (`includeInactive=true` for all) |
| GET | /api/v1/felling/teams/{code} | READ | One team |
| POST | /api/v1/felling/teams | APPROVE | Add a team |
| PUT | /api/v1/felling/teams/{code} | APPROVE | Change a team or make it inactive |
| GET | /api/v1/felling/coordinators | READ | Names of people who can coordinate felling or lead a team |

Work order body (`WorkOrderInput`):

```json
{ "scheduledDate": "2026-12-20", "siteLotId": 4, "teamId": "TEAM-A", "coordinator": "Asela Silva",
  "equipment": ["Chainsaw", "Skidder"], "targetTrees": 10, "notes": "Dry-season road only", "version": 0 }
```

The response (`WorkOrderView`) matches the frontend's `FellingWorkOrder`: `workOrderId` (WO-yyyy-nnnnnn), `permitId`
(the permit number), `siteLot`, `latitude` / `longitude`, `teamName`, `teamLeader`, `equipment`, `assignedTrees`,
`cancelReason`, `history` and `version`.

## Rules

- **BR-06**: planning an order, or re-planning a PLANNED one, needs the lot's current felling permit to be ACTIVE and
  not expired; so does starting it (`ExpiredLicenceBlockRule`, error `PERMIT_NOT_VALID`). A lot without a permit gives
  `NO_PERMIT`. The permit is copied onto the order when it is saved.
- A new order can't be scheduled in the past; a planned one can't be moved into the past.
- Closed lots (FR-10) can't get work orders (`LOT_CLOSED`). Once started, the lot can't change (`LOT_LOCKED`).
- Team: active team, by code or id (`UNKNOWN_TEAM`). Coordinator: an active user whose role may update felling work,
  not ADMIN (`UNKNOWN_COORDINATOR`). Equipment: from the list in `WorkOrderService.EQUIPMENT` (until FR-18 has a register).
- Trees: only APPROVED trees of the order's lot (`TREE_NOT_APPROVED`, `TREE_NOT_ON_LOT`), not already on another open
  order (`TREE_ASSIGNED`), and no more than `targetTrees` (`TARGET_REACHED`). Completing or cancelling releases the
  trees not felled, so they can go on a new order.
- A completed or cancelled order can't be changed (`CLOSED`); start / complete / cancel from the wrong status gives
  `BAD_STATUS`.
- Teams are never deleted; a team with open orders can't be made inactive (`TEAM_IN_USE`). Inactive teams leave the
  drop-downs here and in FR-14 replanting.

Error codes are in `service/WorkOrderErrorCode.java`; field errors carry `details.field`.

## For other FRs

- FR-16 felled trees: `WorkOrderService.ref(id)` gives the order's lot, permit, team and status. When a tree is felled
  against an order, set its `felling.work_order_trees.status` to `FELLED`.
- FR-14 replanting reads `felling.teams` by SQL (no Java dependency from the site module).

## Tables

`felling.teams` (+ `members`), `felling.work_orders` (+ `lot_id`, `coordinator`, `target_trees`, `cancel_reason`,
`started_at`, `completed_at`), `felling.work_order_equipment`, `felling.work_order_trees`, `felling.work_order_events`.
Migration: `V2026_12_16_0900__fr15_work_order_fields.sql`.

## Tests

`src/test/java/lk/timbertrack/felling/fr15_work_orders/WorkOrderIntegrationTest.java`.
