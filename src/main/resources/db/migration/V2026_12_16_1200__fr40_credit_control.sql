-- FR-40 credit control (BR-08 credit limit, BR-07 four-eyes, BR-09 logged changes).
-- Overrides let one order through over the limit once a second person approves; holds, limit changes and payment
-- reminders are kept in sales.credit_events.

ALTER TABLE sales.credit_overrides
    ADD COLUMN decision_note text,
    ADD COLUMN decided_at    timestamptz;

ALTER TABLE sales.credit_overrides
    ADD CONSTRAINT fk_credit_overrides_requested_by FOREIGN KEY (requested_by) REFERENCES auth.users (id),
    ADD CONSTRAINT fk_credit_overrides_approved_by FOREIGN KEY (approved_by) REFERENCES auth.users (id),
    ADD CONSTRAINT ck_credit_overrides_amount CHECK (amount_lkr IS NULL OR amount_lkr >= 0),
    ADD CONSTRAINT ck_credit_overrides_reason CHECK (reason IS NULL OR length(btrim(reason)) >= 10),
    -- BR-07: whoever asked does not decide.
    ADD CONSTRAINT ck_credit_overrides_four_eyes CHECK (approved_by IS NULL OR requested_by IS NULL OR approved_by <> requested_by),
    -- A rejection says why.
    ADD CONSTRAINT ck_credit_overrides_rejected CHECK (status <> 'REJECTED' OR length(btrim(decision_note)) >= 10);

-- One open or approved request per order.
CREATE UNIQUE INDEX ux_credit_overrides_order ON sales.credit_overrides (order_id) WHERE order_id IS NOT NULL AND status <> 'REJECTED';

UPDATE sales.credit_events SET at = COALESCE(at, created_at) WHERE at IS NULL;

ALTER TABLE sales.credit_events
    ALTER COLUMN at SET DEFAULT now(),
    ALTER COLUMN at SET NOT NULL,
    ADD CONSTRAINT fk_credit_events_by_user FOREIGN KEY (by_user) REFERENCES auth.users (id),
    ADD CONSTRAINT ck_credit_events_event CHECK (event IN ('HOLD', 'RELEASE', 'LIMIT', 'REMINDER'));

CREATE INDEX ix_credit_events_at ON sales.credit_events (customer_id, at DESC);

ALTER TABLE sales.customers
    ADD CONSTRAINT ck_customers_credit_limit CHECK (credit_limit IS NULL OR credit_limit >= 0);
