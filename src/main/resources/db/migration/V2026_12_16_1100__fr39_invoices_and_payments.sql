-- FR-39 invoicing and payments (screens S-10.x, sequence diagrams H and J).
-- Invoices: DRAFT -> ISSUED -> VOID (with a reason, BR-09). Payments: PENDING_CLEARANCE (cheques) -> CLEARED or BOUNCED.

-- VAT applied to new invoices (master data S-12.10). Admins change it in the settings screen.
INSERT INTO admin.system_settings (section, "values")
VALUES ('finance', '{"vatRatePct": 18}')
ON CONFLICT (section) DO NOTHING;

ALTER TABLE sales.invoices
    ADD COLUMN tax_rate  numeric(5,2) NOT NULL DEFAULT 18,
    ADD COLUMN issued_at timestamptz,
    ADD COLUMN issued_by bigint,
    ADD COLUMN voided_at timestamptz,
    ADD COLUMN voided_by bigint;

ALTER TABLE sales.invoices
    ADD CONSTRAINT fk_invoices_issued_by FOREIGN KEY (issued_by) REFERENCES auth.users (id),
    ADD CONSTRAINT fk_invoices_voided_by FOREIGN KEY (voided_by) REFERENCES auth.users (id),
    ADD CONSTRAINT ck_invoices_tax_rate CHECK (tax_rate BETWEEN 0 AND 100),
    ADD CONSTRAINT ck_invoices_dates CHECK (due_date IS NULL OR issue_date IS NULL OR due_date >= issue_date),
    ADD CONSTRAINT ck_invoices_amounts CHECK ((subtotal IS NULL OR subtotal >= 0) AND (tax_total IS NULL OR tax_total >= 0)
        AND (total IS NULL OR total >= 0) AND paid_total >= 0),
    -- BR-09: a void keeps the invoice and says why.
    ADD CONSTRAINT ck_invoices_void_reason CHECK (status <> 'VOID' OR length(btrim(void_reason)) >= 10);

-- An order is invoiced once; voiding the invoice frees the order again.
CREATE UNIQUE INDEX ux_invoices_open_order ON sales.invoices (order_id) WHERE order_id IS NOT NULL AND status <> 'VOID';
CREATE INDEX ix_invoices_status ON sales.invoices (status, issue_date);

-- What the customer sees on the line, and the species name as invoiced (species_id stays when it matches master data).
ALTER TABLE sales.invoice_lines
    ADD COLUMN description  text,
    ADD COLUMN species_name text;

ALTER TABLE sales.invoice_lines
    ADD CONSTRAINT ck_invoice_lines_quantity CHECK (quantity_m3 IS NULL OR quantity_m3 > 0),
    ADD CONSTRAINT ck_invoice_lines_price CHECK (unit_price IS NULL OR unit_price >= 0);

ALTER TABLE sales.payments
    ADD COLUMN cleared_at timestamptz,
    ADD COLUMN cleared_by bigint,
    ADD COLUMN bounced_at timestamptz,
    ADD COLUMN bounced_by bigint;

ALTER TABLE sales.payments
    ADD CONSTRAINT fk_payments_cleared_by FOREIGN KEY (cleared_by) REFERENCES auth.users (id),
    ADD CONSTRAINT fk_payments_bounced_by FOREIGN KEY (bounced_by) REFERENCES auth.users (id),
    ADD CONSTRAINT ck_payments_amount CHECK (amount IS NULL OR amount > 0),
    ADD CONSTRAINT ck_payments_method CHECK (method IS NULL OR method IN ('CASH', 'BANK_TRANSFER', 'CHEQUE', 'CARD')),
    -- Anything but cash carries a bank / cheque / card reference, so the bank statement can be matched.
    ADD CONSTRAINT ck_payments_reference CHECK (method IS NULL OR method = 'CASH' OR length(btrim(reference)) > 0),
    ADD CONSTRAINT ck_payments_unallocated CHECK (unallocated IS NULL OR unallocated >= 0);

CREATE INDEX ix_payments_status ON sales.payments (status, paid_on);

ALTER TABLE sales.payment_allocations
    ADD CONSTRAINT ck_payment_allocations_amount CHECK (amount IS NULL OR amount > 0),
    ADD CONSTRAINT uq_payment_allocations_invoice UNIQUE (payment_id, invoice_id);
