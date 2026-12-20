# FR-12 Tree approval

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/site/fr12_tree_approval` |
| Java package | `lk.timbertrack.site.fr12_tree_approval` |
| Frontend folder | `src/modules/site-tree/fr-12-tree-approval` in timber-frontend |
| Branch | `feature/fr-12-tree-approval` |
| Permission area | `TREES_FELLING` (approve, reject, re-open need APPROVE) |
| Screen | S-03.4 Tree approval |

## What it does

The queue is not a copy: it reads the FR-11 survey with each tree's FR-10 lot, the lot's felling permit (the newest
permit still in use, the same rule as FR-10) with its FR-06 figures, and the FR-13 protected / restricted list.
Only APPROVED trees can be felled (FR-15, FR-16).

Approving a PENDING tree runs every check again on the server, in the same order as the review dialog
(`schemas/approval-checks.ts` in the frontend):

| Check | Rule | Fails when |
| --- | --- | --- |
| `notProtected` | BR-02 | the species is protected and no `approvalRef` is given |
| `validPermit` | BR-06 | the lot has no permit, or it is not ACTIVE today |
| `speciesOnPermit` | | the tree's species is not on the permit |
| `quotaEnough` | BR-01 | approved felling + trees approved but not felled + this tree is over the volume (or tree) quota |
| `surveyComplete` | | girth, height or volume missing |
| `photoGps` | | no photo, or no valid GPS point |

Any failed check = 422 `APPROVAL_CHECKS_FAILED` with `details.failed`. The surveyor can't approve their own tree
(BR-07, 403 `SELF_APPROVAL_NOT_ALLOWED`). Approvals on one permit are serialised (the permit row is locked), so two
approvers can't both take the last of the quota.

Decisions are never deleted (BR-09). A rejected tree, or an approved tree that is not felled yet, can be re-opened
with a reason; it goes back to PENDING. Every decision is a row in `site.tree_approval_events` and in the audit log.
The tree's status itself is changed through `TreeSurveyService.changeStatus` (FR-11).

## Endpoints

| Method | Path | Permission | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/site-tree/tree-approvals | TREES_FELLING.READ | Paged queue, pending first. `q`, `status` (PENDING, APPROVED, REJECTED, PROTECTED, FELLED), `siteLotId` |
| GET | /api/v1/site-tree/tree-approvals/{treeId} | TREES_FELLING.READ | One tree with permit figures and history |
| POST | /api/v1/site-tree/tree-approvals/{treeId}/approve | TREES_FELLING.APPROVE | `{ "note": "...", "approvalRef": "..." }` |
| POST | /api/v1/site-tree/tree-approvals/{treeId}/reject | TREES_FELLING.APPROVE | `{ "reason": "..." }` (10+ characters) |
| POST | /api/v1/site-tree/tree-approvals/{treeId}/reopen | TREES_FELLING.APPROVE | `{ "reason": "..." }` (10+ characters) |
| POST | /api/v1/site-tree/tree-approvals/bulk-approve | TREES_FELLING.APPROVE | `{ "treeIds": [..], "note": "..." }`: each tree on its own; per-tree results |

## Errors

| Code | HTTP | When |
| --- | --- | --- |
| `NOT_PENDING` | 409 | approve / reject a tree that is not PENDING |
| `NOT_DECIDED` | 409 | re-open a tree that is not APPROVED or REJECTED |
| `APPROVAL_CHECKS_FAILED` | 422 | `details.failed` lists the checks |
| `REASON_REQUIRED` | 422 | reason shorter than 10 characters |
| `SELF_APPROVAL_NOT_ALLOWED` | 403 | BR-07 |

## Tables

`site.tree_approval_events` (`approval_ref`, action / reason checks, index on tree and time:
`V2026_12_15_1900__fr12_tree_approval_fields.sql`).

## Tests

`src/test/java/lk/timbertrack/site/fr12_tree_approval/TreeApprovalIntegrationTest.java`: permission, BR-07, approve,
quota committed by approved trees (BR-01), species not on the permit, reject reason, re-open, bulk approve with one
failure, queue order and filters, decision history.
