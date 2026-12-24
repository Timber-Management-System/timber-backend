-- FR-26, FR-27 and FR-28 page fields.
ALTER TABLE sawmill.production_outputs ADD COLUMN history jsonb NOT NULL DEFAULT '[]'::jsonb;
ALTER TABLE sawmill.production_output_lines ADD COLUMN size text;
ALTER TABLE sawmill.machine_downtime ADD COLUMN planned boolean NOT NULL DEFAULT false;
ALTER TABLE sawmill.inspection_evidence ADD COLUMN voided boolean NOT NULL DEFAULT false;
