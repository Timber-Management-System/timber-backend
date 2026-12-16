-- FR-47 Wage inputs. One record per worker per week (the Monday), entered within 7 days after the week ends (BR-10) and
-- approved by someone else (BR-07). Rates are copied into each record so a later rate change does not alter history.
-- Records are never deleted (BR-09): a correction is an adjustment with a reason and the old and new values.

-- ---- finance.workers: crew and site for the weekly crew summary -----------------------------------------------------
ALTER TABLE finance.workers
    ADD COLUMN crew text,
    ADD COLUMN site text,
    ADD CONSTRAINT ck_workers_crew CHECK (crew IS NULL OR crew IN ('FELLING', 'TRANSPORT', 'SAWMILL', 'YARD')),
    ADD CONSTRAINT ck_workers_rates CHECK ((daily_rate IS NULL OR daily_rate >= 0) AND (overtime_rate IS NULL OR overtime_rate >= 0));

-- ---- finance.wage_records ---------------------------------------------------------------------------------------------
ALTER TABLE finance.wage_records
    ADD COLUMN daily_rate    numeric(14,2),
    ADD COLUMN overtime_rate numeric(14,2),
    ADD COLUMN allowances    numeric(14,2) NOT NULL DEFAULT 0,
    ADD COLUMN approved_at   timestamptz,
    ADD CONSTRAINT ck_wage_records_week_start CHECK (extract(isodow FROM week_start) = 1),
    ADD CONSTRAINT ck_wage_records_days CHECK (days_worked IS NULL OR days_worked BETWEEN 0 AND 7),
    ADD CONSTRAINT ck_wage_records_overtime CHECK (overtime_hours IS NULL OR overtime_hours BETWEEN 0 AND 40),
    ADD CONSTRAINT ck_wage_records_amounts CHECK ((daily_rate IS NULL OR daily_rate >= 0) AND (overtime_rate IS NULL OR overtime_rate >= 0)
        AND allowances >= 0 AND (deductions IS NULL OR deductions >= 0) AND (gross IS NULL OR gross >= 0)),
    ADD CONSTRAINT fk_wage_records_submitted_by FOREIGN KEY (submitted_by) REFERENCES auth.users (id),
    ADD CONSTRAINT fk_wage_records_approved_by FOREIGN KEY (approved_by) REFERENCES auth.users (id);

CREATE INDEX ix_wage_records_week_start ON finance.wage_records (week_start DESC);

-- ---- finance.wage_adjustments: the history of corrections ---------------------------------------------------------------
ALTER TABLE finance.wage_adjustments
    -- [{ "field": "otHours", "from": 0, "to": 4 }, ...]
    ADD COLUMN changes jsonb NOT NULL DEFAULT '[]'::jsonb,
    ADD CONSTRAINT ck_wage_adjustments_reason CHECK (reason IS NOT NULL AND length(btrim(reason)) >= 10);
