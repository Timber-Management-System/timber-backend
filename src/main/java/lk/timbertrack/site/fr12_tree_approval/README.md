# FR-12 Tree approval

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/site/fr12_tree_approval` |
| Java package | `lk.timbertrack.site.fr12_tree_approval` |
| Frontend folder | `src/modules/site-tree/fr-12-tree-approval` in timber-frontend |
| Branch | `feature/fr-12-tree-approval` |
| Owner (week plan) | D07 |
| Permission area | `TREES_FELLING` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/site-tree/tree-approvals | TREES_FELLING.READ | Works | List site.tree_approval_events (paging, filters, sort, q) |
| GET | /api/v1/site-tree/tree-approvals/{id} | TREES_FELLING.READ | Works | Get one row |
| POST | /api/v1/site-tree/tree-approvals/{treeId}/approve | TREES_FELLING.APPROVE | 501 TODO | Approve a surveyed tree for felling: tree PENDING_APPROVAL to APPROVED, insert a tree_approval_events row. BR-07 maker-checker. BR-02: protected trees need an approval reference. |
| POST | /api/v1/site-tree/tree-approvals/{treeId}/reject | TREES_FELLING.APPROVE | 501 TODO | Reject a tree with a reason and insert a tree_approval_events row. |
| POST | /api/v1/site-tree/tree-approvals/bulk-approve | TREES_FELLING.APPROVE | 501 TODO | Approve many trees in one request (list of tree ids and versions). |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `site.tree_approval_events` | `TreeApprovalEvent` | `domain/TreeApprovalEvent.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__site_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-02** protected species need an approval reference before felling: `businessrules/br02_protected_species/ProtectedSpeciesRule.java`
- **BR-07** the person who created a record cannot approve it: `businessrules/br07_maker_checker/MakerCheckerRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/TreeApprovalExtrasService.java` → `approve` (now 501): Approve a surveyed tree for felling: tree PENDING_APPROVAL to APPROVED, insert a tree_approval_events row. BR-07 maker-checker. BR-02: protected trees need an approval reference. Replace `JsonNode` with a DTO record.
- [ ] `service/TreeApprovalExtrasService.java` → `reject` (now 501): Reject a tree with a reason and insert a tree_approval_events row. Replace `JsonNode` with a DTO record.
- [ ] `service/TreeApprovalExtrasService.java` → `bulkApprove` (now 501): Approve many trees in one request (list of tree ids and versions). Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/site/fr12_tree_approval/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-12)` and `NotImplementedYetException`.

## Folder layout

```
fr12_tree_approval/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/site-tree/fr-12-tree-approval` works against your endpoints.
