-- FR-18 Equipment, labour and safety, and FR-19 Offline field capture: the fields their pages show.
--
-- FR-18 equipment usage and labour records follow an approval workflow (DRAFT -> SUBMITTED -> APPROVED, back to
-- DRAFT when returned, VOID with a reason). The status, approval, return and void columns exist already
-- (V2026_12_14_1000); this adds who last changed the details (BR-07: they may not approve it), when it was
-- submitted, who voided it, and the free-text fields of the forms.

ALTER TABLE felling.equipment_usage
    ADD COLUMN IF NOT EXISTS operator_name text,
    ADD COLUMN IF NOT EXISTS notes         text,
    ADD COLUMN IF NOT EXISTS submitted_at  timestamptz,
    ADD COLUMN IF NOT EXISTS edited_by     bigint,
    ADD COLUMN IF NOT EXISTS voided_by     bigint;

ALTER TABLE felling.equipment_usage
    ADD CONSTRAINT ck_equipment_usage_condition CHECK (condition IS NULL OR condition IN ('GOOD', 'NEEDS_SERVICE', 'BREAKDOWN')),
    ADD CONSTRAINT fk_equipment_usage_edited_by FOREIGN KEY (edited_by) REFERENCES auth.users (id),
    ADD CONSTRAINT fk_equipment_usage_voided_by FOREIGN KEY (voided_by) REFERENCES auth.users (id);

-- Casual workers have no finance.workers row: their name is kept on the record instead.
ALTER TABLE felling.labour_records
    ADD COLUMN IF NOT EXISTS worker_name  text,
    ADD COLUMN IF NOT EXISTS notes        text,
    ADD COLUMN IF NOT EXISTS submitted_at timestamptz,
    ADD COLUMN IF NOT EXISTS edited_by    bigint,
    ADD COLUMN IF NOT EXISTS voided_by    bigint;

ALTER TABLE felling.labour_records
    ADD CONSTRAINT ck_labour_records_worker CHECK (worker_id IS NOT NULL OR worker_name IS NOT NULL),
    ADD CONSTRAINT fk_labour_records_edited_by FOREIGN KEY (edited_by) REFERENCES auth.users (id),
    ADD CONSTRAINT fk_labour_records_voided_by FOREIGN KEY (voided_by) REFERENCES auth.users (id);

ALTER TABLE felling.safety_incidents
    ADD COLUMN IF NOT EXISTS location           text,
    ADD COLUMN IF NOT EXISTS people_involved    text,
    ADD COLUMN IF NOT EXISTS equipment_involved text,
    ADD COLUMN IF NOT EXISTS immediate_action   text;

-- FR-19: the answer given for an entry sent one by one from the capture page (SYNCED with the server
-- reference, CONFLICT with the server's copy, or QUOTA_HOLD with the quota left), so a retried send gets the
-- same answer, and when the compliance officer was told about a quota hold.
ALTER TABLE felling.field_sync_entries
    ADD COLUMN IF NOT EXISTS outcome     jsonb,
    ADD COLUMN IF NOT EXISTS notified_at timestamptz;
