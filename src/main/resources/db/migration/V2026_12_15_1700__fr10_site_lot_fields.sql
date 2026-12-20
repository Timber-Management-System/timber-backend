-- FR-10 Site and lot: the register works per lot (screen S-03.1), so the owner, ownership, GN division,
-- access notes and GPS point are kept on each lot. The site keeps its name, district and total area.
-- A lot is OPEN or CLOSED; ACTIVE / SURVEY_PENDING / QUOTA_USED are worked out from trees and the permit.

ALTER TABLE site.lots
    ADD COLUMN gn_division   text,
    ADD COLUMN owner         text,
    ADD COLUMN ownership     text,
    ADD COLUMN access_notes  text,
    ADD COLUMN latitude      numeric(9,6),
    ADD COLUMN longitude     numeric(9,6),
    ADD COLUMN closed_reason text,
    ADD COLUMN closed_at     timestamptz,
    ADD COLUMN closed_by     bigint REFERENCES auth.users (id);

UPDATE site.lots SET status = 'OPEN' WHERE status IS NULL OR status NOT IN ('OPEN', 'CLOSED');

ALTER TABLE site.lots
    ALTER COLUMN status SET DEFAULT 'OPEN',
    ALTER COLUMN status SET NOT NULL,
    ADD CONSTRAINT ck_lots_status CHECK (status IN ('OPEN', 'CLOSED')),
    ADD CONSTRAINT ck_lots_ownership CHECK (ownership IS NULL OR ownership IN ('STATE', 'PRIVATE', 'LEASED')),
    ADD CONSTRAINT ck_lots_area CHECK (area_ha IS NULL OR area_ha > 0),
    ADD CONSTRAINT ck_lots_latitude CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90),
    ADD CONSTRAINT ck_lots_longitude CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180),
    ADD CONSTRAINT ck_lots_closed CHECK (status <> 'CLOSED' OR closed_reason IS NOT NULL);

ALTER TABLE site.sites
    ADD CONSTRAINT ck_sites_ownership CHECK (ownership IS NULL OR ownership IN ('STATE', 'PRIVATE', 'LEASED'));

CREATE UNIQUE INDEX uq_sites_name_ci ON site.sites (lower(name)) WHERE name IS NOT NULL;
CREATE INDEX ix_permit_lots_permit_lot ON licence.permit_lots (permit_id, lot_id);
