-- FR-13 Protected species: the list BR-02 reads. A species is never removed (BR-09): it is DELISTED.
-- Species-level changes (ADDED, UPDATED) and the trees a change flags or releases are kept as events.

ALTER TABLE site.protected_species
    ADD COLUMN scientific_name text;

UPDATE site.protected_species SET active = (status <> 'DELISTED');

ALTER TABLE site.protected_species
    ADD CONSTRAINT ck_protected_species_active CHECK (active = (status <> 'DELISTED'));

UPDATE site.protected_species_events SET event = upper(event) WHERE event IS NOT NULL;

ALTER TABLE site.protected_species_events
    ADD COLUMN note        text,
    ADD COLUMN from_status text,
    ADD COLUMN to_status   text,
    ALTER COLUMN at SET DEFAULT now(),
    ADD CONSTRAINT ck_protected_species_events_event CHECK (event IN ('ADDED', 'UPDATED', 'TREE_FLAGGED', 'TREE_RELEASED')),
    ADD CONSTRAINT fk_protected_species_events_by_user FOREIGN KEY (by_user) REFERENCES auth.users (id);

CREATE INDEX IF NOT EXISTS ix_protected_species_events_species_at ON site.protected_species_events (protected_species_id, at);
