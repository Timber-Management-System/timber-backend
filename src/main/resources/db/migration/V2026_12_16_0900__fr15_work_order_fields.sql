-- FR-15 Work orders: felling teams, and work orders on a lot with equipment, assigned trees and a history.

-- Teams -------------------------------------------------------------------------------------------------
UPDATE felling.teams SET name = team_code WHERE name IS NULL;
ALTER TABLE felling.teams ALTER COLUMN name SET NOT NULL;
ALTER TABLE felling.teams ADD COLUMN IF NOT EXISTS members integer NOT NULL DEFAULT 1;
ALTER TABLE felling.teams
    ADD CONSTRAINT ck_teams_members CHECK (members BETWEEN 1 AND 50),
    ADD CONSTRAINT ck_teams_team_code CHECK (team_code ~ '^[A-Z0-9][A-Z0-9-]{1,19}$'),
    ADD CONSTRAINT ck_teams_name CHECK (length(btrim(name)) > 0);
CREATE UNIQUE INDEX IF NOT EXISTS uq_teams_name_lower ON felling.teams (lower(name));

-- Work orders -------------------------------------------------------------------------------------------
ALTER TABLE felling.work_orders
    ADD COLUMN IF NOT EXISTS lot_id        bigint,
    ADD COLUMN IF NOT EXISTS coordinator   text,
    ADD COLUMN IF NOT EXISTS target_trees  integer,
    ADD COLUMN IF NOT EXISTS cancel_reason text,
    ADD COLUMN IF NOT EXISTS started_at    timestamptz,
    ADD COLUMN IF NOT EXISTS completed_at  timestamptz;
ALTER TABLE felling.work_orders
    ADD CONSTRAINT fk_work_orders_lot_id FOREIGN KEY (lot_id) REFERENCES site.lots (id),
    ADD CONSTRAINT fk_work_orders_issued_by FOREIGN KEY (issued_by) REFERENCES auth.users (id),
    ADD CONSTRAINT ck_work_orders_target_trees CHECK (target_trees IS NULL OR target_trees BETWEEN 1 AND 500),
    ADD CONSTRAINT ck_work_orders_dates CHECK (planned_end IS NULL OR planned_start IS NULL OR planned_end >= planned_start),
    ADD CONSTRAINT ck_work_orders_cancel_reason CHECK (status <> 'CANCELLED' OR cancel_reason IS NOT NULL);
CREATE INDEX IF NOT EXISTS ix_work_orders_lot_id ON felling.work_orders (lot_id);
CREATE INDEX IF NOT EXISTS ix_work_orders_status_start ON felling.work_orders (status, planned_start);

-- Equipment: one row per item on the order.
ALTER TABLE felling.work_order_equipment
    ADD CONSTRAINT ck_work_order_equipment_quantity CHECK (quantity IS NULL OR quantity > 0);
ALTER TABLE felling.work_order_equipment ALTER COLUMN equipment SET NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uq_work_order_equipment_item ON felling.work_order_equipment (work_order_id, lower(equipment));

-- Trees the team is to fell: ASSIGNED, FELLED (FR-16), or RELEASED when the order ends without felling it.
UPDATE felling.work_order_trees SET status = 'ASSIGNED' WHERE status IS NULL;
ALTER TABLE felling.work_order_trees ALTER COLUMN status SET DEFAULT 'ASSIGNED';
ALTER TABLE felling.work_order_trees ALTER COLUMN status SET NOT NULL;
ALTER TABLE felling.work_order_trees ALTER COLUMN tree_id SET NOT NULL;
ALTER TABLE felling.work_order_trees
    ADD CONSTRAINT ck_work_order_trees_status CHECK (status IN ('ASSIGNED', 'FELLED', 'RELEASED'));
CREATE UNIQUE INDEX IF NOT EXISTS uq_work_order_trees_tree ON felling.work_order_trees (work_order_id, tree_id);

-- History (never changed or deleted).
UPDATE felling.work_order_events SET at = created_at WHERE at IS NULL;
ALTER TABLE felling.work_order_events ALTER COLUMN at SET DEFAULT now();
ALTER TABLE felling.work_order_events ALTER COLUMN at SET NOT NULL;
ALTER TABLE felling.work_order_events ALTER COLUMN event SET NOT NULL;
ALTER TABLE felling.work_order_events
    ADD CONSTRAINT ck_work_order_events_event CHECK (event IN ('CREATED', 'UPDATED', 'STARTED', 'COMPLETED', 'CANCELLED')),
    ADD CONSTRAINT fk_work_order_events_by_user FOREIGN KEY (by_user) REFERENCES auth.users (id);
CREATE INDEX IF NOT EXISTS ix_work_order_events_order_at ON felling.work_order_events (work_order_id, at);
