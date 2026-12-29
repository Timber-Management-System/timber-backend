-- FR-12 Tree approval: one row per decision (approve, reject, re-open), kept forever (BR-09).

UPDATE site.tree_approval_events SET action = upper(action) WHERE action IS NOT NULL;

ALTER TABLE site.tree_approval_events
    ADD COLUMN approval_ref text,
    ALTER COLUMN action SET NOT NULL,
    ALTER COLUMN at SET DEFAULT now(),
    ADD CONSTRAINT ck_tree_approval_events_action CHECK (action IN ('APPROVED', 'REJECTED', 'REOPENED')),
    ADD CONSTRAINT ck_tree_approval_events_reason CHECK (action = 'APPROVED' OR length(trim(coalesce(reason, ''))) >= 10),
    ADD CONSTRAINT fk_tree_approval_events_by_user FOREIGN KEY (by_user) REFERENCES auth.users (id);

CREATE INDEX IF NOT EXISTS ix_tree_approval_events_tree_at ON site.tree_approval_events (tree_id, at);
