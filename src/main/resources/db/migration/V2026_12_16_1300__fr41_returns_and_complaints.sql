-- FR-41 Returns and complaints: the columns the frontend case screens show, and the checks behind the case flow
--   raised -> (goods inspected) -> resolution proposed -> approved by a second person (BR-07) -> resolved -> closed.
-- Cases, messages and credit notes are never deleted (BR-09): a claim that is not valid is REJECTED with a reason.

-- ---- sales.cases --------------------------------------------------------------------------------------------------
ALTER TABLE sales.cases
    ADD CONSTRAINT ck_cases_type CHECK (type IN ('RETURN', 'COMPLAINT')),
    ADD CONSTRAINT ck_cases_channel CHECK (channel IN ('PHONE', 'EMAIL', 'PORTAL', 'VISIT')),
    ADD CONSTRAINT ck_cases_category
        CHECK (category IN ('QUALITY', 'WRONG_SIZE', 'SHORT_DELIVERY', 'DAMAGED', 'LATE_DELIVERY', 'BILLING', 'OTHER')),
    ADD CONSTRAINT ck_cases_description CHECK (description IS NULL OR length(btrim(description)) >= 5),
    -- A return is always against an invoice: the returned items are lines of it.
    ADD CONSTRAINT ck_cases_return_invoice CHECK (type IS DISTINCT FROM 'RETURN' OR invoice_id IS NOT NULL),
    ADD CONSTRAINT fk_cases_assigned_to FOREIGN KEY (assigned_to) REFERENCES auth.users (id);

CREATE INDEX ix_cases_status ON sales.cases (status);
CREATE INDEX ix_cases_raised_at ON sales.cases (raised_at DESC);

-- ---- sales.case_items: what the customer sends back or complains about --------------------------------------------
ALTER TABLE sales.case_items
    ADD COLUMN description text,
    ADD COLUMN unit_price  numeric(14,2),
    ADD CONSTRAINT ck_case_items_quantity CHECK (quantity_m3 IS NULL OR quantity_m3 > 0),
    ADD CONSTRAINT ck_case_items_unit_price CHECK (unit_price IS NULL OR unit_price >= 0);

-- ---- sales.case_inspections: one yard inspection per case ----------------------------------------------------------
ALTER TABLE sales.case_inspections
    ADD COLUMN accepted_m3       numeric(12,3),
    -- The FR-31 movement that put the accepted timber back into stock (restock, or re-grade once approved).
    ADD COLUMN stock_movement_id bigint,
    ADD CONSTRAINT ck_case_inspections_condition CHECK (condition IN ('RESTOCK', 'REGRADE', 'WRITE_OFF')),
    ADD CONSTRAINT ck_case_inspections_accepted CHECK (accepted_m3 IS NULL OR accepted_m3 >= 0),
    ADD CONSTRAINT fk_case_inspections_inspected_by FOREIGN KEY (inspected_by) REFERENCES auth.users (id),
    ADD CONSTRAINT fk_case_inspections_stock_movement FOREIGN KEY (stock_movement_id) REFERENCES inventory.stock_movements (id);

CREATE UNIQUE INDEX ux_case_inspections_case ON sales.case_inspections (case_id);

-- ---- sales.case_resolutions: a case can be re-proposed after a rejection, so the latest row is the current one -----
ALTER TABLE sales.case_resolutions
    ADD COLUMN credit_note_id bigint,
    ADD COLUMN decision_note  text,
    ADD COLUMN decided_at     timestamptz,
    ADD CONSTRAINT ck_case_resolutions_type CHECK (type IN ('CREDIT_NOTE', 'REPLACEMENT', 'NO_ACTION')),
    ADD CONSTRAINT ck_case_resolutions_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    ADD CONSTRAINT ck_case_resolutions_amount CHECK (amount IS NULL OR amount >= 0),
    ADD CONSTRAINT ck_case_resolutions_note CHECK (note IS NULL OR length(btrim(note)) >= 5),
    ADD CONSTRAINT fk_case_resolutions_credit_note FOREIGN KEY (credit_note_id) REFERENCES sales.credit_notes (id),
    ADD CONSTRAINT fk_case_resolutions_approved_by FOREIGN KEY (approved_by) REFERENCES auth.users (id);

-- Only one resolution waits for a decision at a time.
CREATE UNIQUE INDEX ux_case_resolutions_pending ON sales.case_resolutions (case_id) WHERE status = 'PENDING';

-- ---- sales.case_messages: replies to the customer (shown in the portal) and internal notes ------------------------
ALTER TABLE sales.case_messages
    ADD CONSTRAINT ck_case_messages_body CHECK (body IS NOT NULL AND length(btrim(body)) > 0),
    ADD CONSTRAINT fk_case_messages_author FOREIGN KEY (author_id) REFERENCES auth.users (id);

-- ---- sales.credit_notes: raised from a case resolution, approved by someone else (BR-07) -------------------------
ALTER TABLE sales.credit_notes
    ADD COLUMN decision_note text,
    ADD COLUMN decided_at    timestamptz,
    ADD CONSTRAINT ck_credit_notes_amount CHECK (amount IS NULL OR amount > 0),
    ADD CONSTRAINT fk_credit_notes_approved_by FOREIGN KEY (approved_by) REFERENCES auth.users (id);
