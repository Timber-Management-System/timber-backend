# Business rules

The 15 business rules from the SRS are plain Java classes in `src/main/java/lk/timbertrack/businessrules`.
They have no Spring, no database and no HTTP, so they are fast to unit test and the same everywhere.
FR services load the data, then call the rule. A broken rule throws `BusinessRuleViolation`, which the API
turns into an `ApiError` with the rule's code (docs/05-error-codes.md).

| Rule | Class | Method | Meaning |
| --- | --- | --- | --- |
| BR-01 | `br01_permit_quota.PermitQuotaRule` | `check(quotaTrees, usedTrees, quotaM3, usedM3, addTrees, addM3)` | felling can never pass the permit's tree count or m³ per species |
| BR-02 | `br02_protected_species.ProtectedSpeciesRule` | `check(protectedSpecies, approvalRef)` | a protected species needs an approval reference |
| BR-03 | `br03_log_traceability.LogTraceabilityRule` | `check(felledTreeId, permitId)` | every log links to a felled tree and a permit |
| BR-04 | `br04_transport_permit.TransportPermitRule` | `check(status, validFrom, validTo, day, maxM3, ...)` | trips need an ACTIVE, in-date transport permit with m³ left |
| BR-05 | `br05_no_negative_stock.StockAvailabilityRule` | `check(onHand, reserved, requested)`, `available(...)` | never take more than on hand minus reserved |
| BR-06 | `br06_expired_licence_block.ExpiredLicenceBlockRule` | `check(what, status, expiresOn, today)` | expired or suspended licences/permits block new work |
| BR-07 | `br07_maker_checker.MakerCheckerRule` | `check(makerId, checkerId)` | the creator cannot approve (also a DB CHECK) |
| BR-08 | `br08_credit_limit.CreditLimitRule` | `check(onHold, creditLimit, outstanding, newAmount, overrideApproved)` | over the limit or on hold needs an approved override |
| BR-09 | `br09_no_delete.NoDeletePolicy` | (filter + DB grants) | no deletes anywhere |
| BR-10 | `br10_entry_deadline.EntryDeadlineRule` | `check(workDate, today, deadlineDays)` | field data must be entered within N days |
| BR-11 | `br11_transport_tolerance.TransportToleranceRule` | `evaluate(expectedM3, receivedM3, tolerancePct)` → `Result` | outside tolerance opens a variance case |
| BR-12 | `br12_export_documents.ExportDocumentsRule` | `check(Collection<DocumentState>)` | all required export documents VERIFIED before dispatch |
| BR-13 | `br13_volume_method.VolumeCalculator` | `volumeM3(formula, lengthM, smallEndCm, midCm, ...)`, `diameterFromGirth(girthCm)`, `checkEditable(status)` | one approved formula and rounding for every m³ |
| BR-14 | `br14_yield_wastage.YieldWastageRule` | `check(inputM3, outputM3, wastageM3, tolerancePct)` | input = output + wastage within tolerance |
| BR-15 | `br15_bark_basis.BarkBasisRule` | `check(expectedBasis, actualBasis)` | compare volumes on the same bark basis |

Open each class for the exact parameters and Javadoc. Every rule has a unit test in
`src/test/java/lk/timbertrack/businessrules`.

## Using a rule in a service

```java
@Transactional
public SalesOrderResponse confirm(Long id, ActionRequest body) {
    SalesOrder order = load(id);
    Customer customer = customerService.loadForCredit(order.getCustomerId());   // other module: its service
    CreditLimitRule.check(customer.getOnHold(), customer.getCreditLimit(),
            customer.getOutstanding(), order.getTotal(), creditOverrides.isApproved(order.getId()));
    return transition(id, body, "confirm", Set.of("DRAFT"), "CONFIRMED", false, e -> { });
}
```

Rules:

- Check **before** you change anything, inside the same `@Transactional` method.
- When two requests could race (stock, quota), lock the row first: add a repository method with
  `@Lock(LockModeType.PESSIMISTIC_WRITE)` and load through it, then check, then update.
- Never copy a rule's logic into your service. If a rule needs to change, open a **Business rule** issue:
  admins own `businessrules/`.

## Which FR uses which rule

| Rule | FRs |
| --- | --- |
| BR-01 | FR-05, FR-06, FR-16, FR-19 |
| BR-02 | FR-06, FR-11, FR-12, FR-13, FR-15 |
| BR-03 | FR-16, FR-17, FR-19, FR-24, FR-33, FR-54 |
| BR-04 | FR-08, FR-20 |
| BR-05 | FR-25, FR-29, FR-31, FR-36, FR-38, FR-45 |
| BR-06 | FR-04, FR-05, FR-07, FR-08, FR-15 |
| BR-07 | FR-02, FR-05, FR-08, FR-12, FR-22, FR-31, FR-32, FR-36, FR-37, FR-39, FR-40, FR-41, FR-44, FR-46, FR-47, FR-48, FR-57 |
| BR-08 | FR-35, FR-36, FR-38, FR-40 |
| BR-09 | everywhere (built in) |
| BR-10 | FR-16, FR-18, FR-19, FR-47 |
| BR-11 | FR-20, FR-21, FR-22 |
| BR-12 | FR-43 |
| BR-13 | FR-11, FR-17, FR-24, FR-57 |
| BR-14 | FR-26, FR-51 |
| BR-15 | FR-17, FR-57 |
