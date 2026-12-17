-- FR-49 Profitability: margin target and floor (S-28.7). Lines under the target are amber, under the floor red.
ALTER TABLE finance.margin_settings
    ADD CONSTRAINT ck_margin_settings_range CHECK (target_margin_pct BETWEEN 0 AND 100 AND warning_margin_pct BETWEEN 0 AND 100),
    ADD CONSTRAINT ck_margin_settings_order CHECK (warning_margin_pct <= target_margin_pct),
    ALTER COLUMN effective_from SET NOT NULL;

CREATE INDEX ix_margin_settings_effective ON finance.margin_settings (effective_from DESC);
