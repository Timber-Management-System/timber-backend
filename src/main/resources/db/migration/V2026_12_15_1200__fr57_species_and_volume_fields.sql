-- FR-57 Master data: the species fields of screens S-22.1 / S-22.2 and the volume settings of S-12.4.
-- Additive only. Real species names and legal status come from the client's master data (PDD 3.4).
ALTER TABLE admin.species
    ADD COLUMN IF NOT EXISTS name_si             text,
    ADD COLUMN IF NOT EXISTS name_ta             text,
    ADD COLUMN IF NOT EXISTS trade_group         text,
    ADD COLUMN IF NOT EXISTS yield_target_pct    numeric(5,2),
    ADD COLUMN IF NOT EXISTS allowed_grades      jsonb NOT NULL DEFAULT '["A", "B", "C", "Reject"]'::jsonb,
    ADD COLUMN IF NOT EXISTS is_protected        boolean NOT NULL DEFAULT false,
    ADD COLUMN IF NOT EXISTS special_permit      boolean NOT NULL DEFAULT false,
    ADD COLUMN IF NOT EXISTS legal_reference     text,
    ADD COLUMN IF NOT EXISTS deactivation_reason text;

ALTER TABLE admin.species
    ADD CONSTRAINT ck_species_yield_target CHECK (yield_target_pct IS NULL OR yield_target_pct BETWEEN 0 AND 100),
    ADD CONSTRAINT ck_species_density CHECK (density_kg_m3 IS NULL OR density_kg_m3 > 0),
    ADD CONSTRAINT ck_species_code_upper CHECK (code = upper(code));

-- BR-13 / BR-14 / BR-15: one bark basis, units and by-product treatment next to the volume method.
ALTER TABLE admin.volume_settings
    ADD COLUMN IF NOT EXISTS bark_basis           text NOT NULL DEFAULT 'UNDER_BARK',
    ADD COLUMN IF NOT EXISTS volume_unit          text NOT NULL DEFAULT 'M3',
    ADD COLUMN IF NOT EXISTS diameter_unit        text NOT NULL DEFAULT 'CM',
    ADD COLUMN IF NOT EXISTS by_products_count_as text NOT NULL DEFAULT 'BY_PRODUCT';

ALTER TABLE admin.volume_settings
    ADD CONSTRAINT ck_volume_settings_bark_basis CHECK (bark_basis IN ('UNDER_BARK', 'OVER_BARK')),
    ADD CONSTRAINT ck_volume_settings_volume_unit CHECK (volume_unit IN ('M3', 'M3_CFT')),
    ADD CONSTRAINT ck_volume_settings_diameter_unit CHECK (diameter_unit IN ('CM', 'M', 'IN')),
    ADD CONSTRAINT ck_volume_settings_by_products CHECK (by_products_count_as IN ('BY_PRODUCT', 'WASTAGE'));
