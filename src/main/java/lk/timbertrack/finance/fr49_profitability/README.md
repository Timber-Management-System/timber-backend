# FR-49 Profitability

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/finance/fr49_profitability` |
| Java package | `lk.timbertrack.finance.fr49_profitability` |
| Frontend folder | `src/modules/finance/fr-49-profitability` in timber-frontend |
| Branch | `feature/fr-49-profitability` |
| Owner (week plan) | D22 |
| Permission area | `INVOICES_PAYMENTS` |

Revenue, cost and margin of every issued invoice line, which the screen groups by site, product or customer and by
period. Lines under the margin target are amber, under the floor red. Built on FR-39 invoices (stacked on
`feature/fr-39-invoicing-payments`).

```
revenue = quantity × unit price − the line's share of approved credit notes before VAT
          (share = line value ÷ invoice subtotal; credit before VAT = credit ÷ (1 + VAT %))
cost    = quantity × approved cost per m³ of each part: TIMBER, FELLING, TRANSPORT, SAWMILL, OVERHEAD
margin% = (revenue − cost) ÷ revenue
```

## Endpoints

"Margin readers" = INVOICES_PAYMENTS CREATE or APPROVE, CUSTOMERS_SALES APPROVE (management, owner) or the Auditor role,
as the frontend's ProfitabilityPage. Margins are commercially sensitive.

| Method | Path | Permission | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/finance/profitability | margin readers | `{ lines, rates, settings }`: lines of the last 2 years, the cost rates in force today, `targetPct` and `floorPct` |
| GET | /api/v1/finance/profitability/margin-settings, /{id} | INVOICES_PAYMENTS.READ | Margin settings history |
| POST | /api/v1/finance/profitability/margin-settings | INVOICES_PAYMENTS.CREATE | New `targetMarginPct`, `warningMarginPct` (the floor), `effectiveFrom` |
| PUT | /api/v1/finance/profitability/margin-settings/{id} | INVOICES_PAYMENTS.UPDATE | Change one (with `version`) |

The settings in force are the latest with `effectiveFrom` on or before today (20 % / 10 % if none). Both are 0–100 and
the floor is not above the target (`VALIDATION_FAILED`).

## Where the numbers come from

- **Revenue:** `sales.invoices` with status ISSUED and their lines (FR-39), approved `sales.credit_notes` (FR-41).
- **Cost:** FR-46's `finance.cost_rates`, rows with `status = 'APPROVED'` and `rate_type` one of the part names above,
  `value` in LKR per m³. The rate in force on the invoice date is used; a part without one counts as 0. The rates are
  company-wide (the response shows them with site and species `*`). When FR-46 adds rates per site or species, extend
  `ProfitabilityService.partsOn`.
- **Site (FR-33 traceability):** from the dispatched stock of the invoice (its dispatch, or the order's dispatches):
  the log the stock item came from, or the main log of the sawmill order that produced it → felled tree → work order →
  site. A line that can't be traced shows `Not traced`.

All read-only SQL; this FR owns only `finance.margin_settings`.

## Tables

`V2026_12_17_1000__fr49_profitability.sql`: checks on `finance.margin_settings` (0–100, floor ≤ target, start date
required) and an index on `effective_from`.

Tests: `src/test/java/lk/timbertrack/finance/fr49_profitability/ProfitabilityIntegrationTest.java`.
