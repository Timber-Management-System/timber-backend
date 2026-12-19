-- FR-25. Non-reserving drafts, auditable removals, and planned-output dimensions.
-- Do not rename this file once it has been applied to a shared database.
ALTER TABLE sawmill.processing_inputs
    ADD COLUMN voided boolean NOT NULL DEFAULT false,
    ADD COLUMN allocated boolean NOT NULL DEFAULT false;

-- Preserve log claims belonging to existing non-draft, non-cancelled orders.
-- This is an FR-25 claim only, not an inventory reservation or stock movement.
UPDATE sawmill.processing_inputs i
SET allocated = true
FROM sawmill.processing_orders o
WHERE o.id = i.order_id AND o.status NOT IN ('DRAFT', 'CANCELLED');

ALTER TABLE sawmill.processing_inputs DROP CONSTRAINT uq_processing_inputs_log_id;
-- The original foreign-key migration linked the parent order, but not the input log.
ALTER TABLE sawmill.processing_inputs
    ADD CONSTRAINT fk_processing_inputs_log_id FOREIGN KEY (log_id)
        REFERENCES felling.logs (id) NOT VALID;
CREATE UNIQUE INDEX uq_processing_inputs_active_order_log
    ON sawmill.processing_inputs (order_id, log_id) WHERE NOT voided;
CREATE UNIQUE INDEX uq_processing_inputs_allocated_log
    ON sawmill.processing_inputs (log_id) WHERE allocated AND NOT voided;
ALTER TABLE sawmill.processing_inputs
    ADD CONSTRAINT ck_processing_inputs_voided_allocation CHECK (NOT (voided AND allocated));

ALTER TABLE sawmill.planned_outputs
    ADD COLUMN grade text,
    ADD COLUMN width_mm numeric(9,2),
    ADD COLUMN thickness_mm numeric(9,2),
    ADD COLUMN voided boolean NOT NULL DEFAULT false,
    ALTER COLUMN length_m TYPE numeric(6,3);

-- Existing legacy rows are retained; new writes must respect these constraints.
ALTER TABLE sawmill.processing_orders
    ADD CONSTRAINT ck_processing_orders_draft_step CHECK (draft_step BETWEEN 0 AND 2) NOT VALID,
    ADD CONSTRAINT ck_processing_orders_cancel_reason
        CHECK (status <> 'CANCELLED' OR (cancel_reason IS NOT NULL AND btrim(cancel_reason) <> '')) NOT VALID;
