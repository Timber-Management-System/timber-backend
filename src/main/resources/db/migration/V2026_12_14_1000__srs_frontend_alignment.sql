-- =====================================================================================================
-- TimberTrack backend: align the schema with the SRS and the frontend types
-- File:    V2026_12_14_1000__srs_frontend_alignment.sql
-- Folder:  src/main/resources/db/migration/   (runs after V2026_12_14_0980__grants.sql)
--
-- Why this file exists
--   A draft "Timber_V1__init_schema.sql" was shared for review. It cannot be used: it uses uuid ids,
--   one public schema, no version/created_by/updated_by columns, about 70 tables instead of 117, and
--   a V1 file name that sorts BEFORE the existing V2026_12_14_* migrations, so Flyway would refuse it.
--   The existing 17 migrations stay the source of truth. This one migration closes the gaps that
--   were found when the schema was checked against the SRS (it wins any conflict, SRS 1.4) and the
--   frontend src/modules/**/types files.
--
-- Rules followed
--   * Only additive changes: ADD COLUMN IF NOT EXISTS, widened CHECK lists, new seed rows.
--     No column is dropped or renamed, and no existing status value is removed, so every current
--     entity, mapper and test keeps working.
--   * New columns are nullable or have a DEFAULT, so current JPA inserts that do not know them work.
--   * Status columns are text + CHECK (DAT-06). Constraint names follow ck_<table>_<what>.
--   * New foreign keys follow fk_<table>_<column> with an index ix_<table>_<column>.
--   * No DELETE anywhere (BR-09). Legacy roles are deactivated, not removed.
--   * Grants: 0980 set ALTER DEFAULT PRIVILEGES, and no new tables are created, so nothing to grant.
-- =====================================================================================================


-- -----------------------------------------------------------------------------------------------------
-- FR-01 / SRS 2.3 + 3.2: the 14 roles and the default permission matrix
-- Backend seeded 10 roles; SRS and the frontend (src/shared/lib/auth/roles.ts) use 14.
-- ADMIN and AUDITOR are deliberately left as seeded in 0970 (see "Held back" at the end of this file).
-- -----------------------------------------------------------------------------------------------------
INSERT INTO auth.roles (code, name, description, is_system, active) VALUES
    ('MANAGEMENT',          'Management',            'Dashboards, reports, sales approvals',                      true,  true),
    ('OWNER',               'Company owner',         'Overview, approvals, report schedules (SRS 3.2: owner to confirm)', false, true),
    ('COMPLIANCE',          'Compliance officer',    'Licences, permits, quotas, documents, compliance reports',  false, true),
    ('FORESTRY_SUPERVISOR', 'Forestry supervisor',   'Sites, surveys, tree approval, work orders',                false, true),
    ('FIELD_TEAM',          'Field team',            'Tree survey, felling, log tags (mobile, often offline)',    false, true),
    ('TRANSPORT',           'Transport coordinator', 'Trips, delivery notes, fleet',                              false, true),
    ('YARD_MANAGER',        'Yard / mill manager',   'Log receiving, stock, adjustments',                         false, true),
    ('SAWMILL_MANAGER',     'Sawmill manager',       'Processing, output, machines, grading (SRS 3.2: owner to confirm)', false, true),
    ('SALES',               'Sales officer',         'Customers, quotations, orders, dispatch',                   false, true),
    ('PURCHASING',          'Purchasing officer',    'Suppliers, purchase orders, goods received (SRS 3.2: owner to confirm)', false, true)
ON CONFLICT (code) DO NOTHING;

-- Roles that SRS 3.2 redefines from scratch: clear what 0970 gave them first (UPDATE, never DELETE).
UPDATE auth.role_permissions rp
   SET can_create = false, can_read = false, can_update = false, can_approve = false, updated_at = now()
  FROM auth.roles r
 WHERE r.id = rp.role_id
   AND r.code IN ('ACCOUNTANT', 'CUSTOMER');

-- SRS 3.2 matrix. One row per role and area that has at least one right; "-" in the SRS means no row.
WITH m (code, area, c, r, u, a) AS (VALUES
    -- Management:         R R R R R R RA R R CRU
    ('MANAGEMENT', 'USERS_SETTINGS',     false, true,  false, false),
    ('MANAGEMENT', 'LICENCES_PERMITS',   false, true,  false, false),
    ('MANAGEMENT', 'TREES_FELLING',      false, true,  false, false),
    ('MANAGEMENT', 'TRANSPORT',          false, true,  false, false),
    ('MANAGEMENT', 'PRODUCTION',         false, true,  false, false),
    ('MANAGEMENT', 'INVENTORY',          false, true,  false, false),
    ('MANAGEMENT', 'CUSTOMERS_SALES',    false, true,  false, true ),
    ('MANAGEMENT', 'INVOICES_PAYMENTS',  false, true,  false, false),
    ('MANAGEMENT', 'PROCUREMENT',        false, true,  false, false),
    ('MANAGEMENT', 'REPORTS',            true,  true,  true,  false),
    -- Company owner:      R R R R R R RA RA R CRU
    ('OWNER', 'USERS_SETTINGS',          false, true,  false, false),
    ('OWNER', 'LICENCES_PERMITS',        false, true,  false, false),
    ('OWNER', 'TREES_FELLING',           false, true,  false, false),
    ('OWNER', 'TRANSPORT',               false, true,  false, false),
    ('OWNER', 'PRODUCTION',              false, true,  false, false),
    ('OWNER', 'INVENTORY',               false, true,  false, false),
    ('OWNER', 'CUSTOMERS_SALES',         false, true,  false, true ),
    ('OWNER', 'INVOICES_PAYMENTS',       false, true,  false, true ),
    ('OWNER', 'PROCUREMENT',             false, true,  false, false),
    ('OWNER', 'REPORTS',                 true,  true,  true,  false),
    -- Compliance officer: - CRUA R R R R - - - CRU
    ('COMPLIANCE', 'LICENCES_PERMITS',   true,  true,  true,  true ),
    ('COMPLIANCE', 'TREES_FELLING',      false, true,  false, false),
    ('COMPLIANCE', 'TRANSPORT',          false, true,  false, false),
    ('COMPLIANCE', 'PRODUCTION',         false, true,  false, false),
    ('COMPLIANCE', 'INVENTORY',          false, true,  false, false),
    ('COMPLIANCE', 'REPORTS',            true,  true,  true,  false),
    -- Forestry supervisor: - R CRUA R - R - - - R
    ('FORESTRY_SUPERVISOR', 'LICENCES_PERMITS', false, true, false, false),
    ('FORESTRY_SUPERVISOR', 'TREES_FELLING',    true,  true, true,  true ),
    ('FORESTRY_SUPERVISOR', 'TRANSPORT',        false, true, false, false),
    ('FORESTRY_SUPERVISOR', 'INVENTORY',        false, true, false, false),
    ('FORESTRY_SUPERVISOR', 'REPORTS',          false, true, false, false),
    -- Field team:         - R CRU R - - - - - -
    ('FIELD_TEAM', 'LICENCES_PERMITS',   false, true,  false, false),
    ('FIELD_TEAM', 'TREES_FELLING',      true,  true,  true,  false),
    ('FIELD_TEAM', 'TRANSPORT',          false, true,  false, false),
    -- Transport coordinator: - R - CRU - R R - - R
    ('TRANSPORT', 'LICENCES_PERMITS',    false, true,  false, false),
    ('TRANSPORT', 'TRANSPORT',           true,  true,  true,  false),
    ('TRANSPORT', 'INVENTORY',           false, true,  false, false),
    ('TRANSPORT', 'CUSTOMERS_SALES',     false, true,  false, false),
    ('TRANSPORT', 'REPORTS',             false, true,  false, false),
    -- Yard / mill manager: - - R R CRU CRUA R - R R
    ('YARD_MANAGER', 'TREES_FELLING',    false, true,  false, false),
    ('YARD_MANAGER', 'TRANSPORT',        false, true,  false, false),
    ('YARD_MANAGER', 'PRODUCTION',       true,  true,  true,  false),
    ('YARD_MANAGER', 'INVENTORY',        true,  true,  true,  true ),
    ('YARD_MANAGER', 'CUSTOMERS_SALES',  false, true,  false, false),
    ('YARD_MANAGER', 'PROCUREMENT',      false, true,  false, false),
    ('YARD_MANAGER', 'REPORTS',          false, true,  false, false),
    -- Sawmill manager:    - - R R CRU R - - - R
    ('SAWMILL_MANAGER', 'TREES_FELLING', false, true,  false, false),
    ('SAWMILL_MANAGER', 'TRANSPORT',     false, true,  false, false),
    ('SAWMILL_MANAGER', 'PRODUCTION',    true,  true,  true,  false),
    ('SAWMILL_MANAGER', 'INVENTORY',     false, true,  false, false),
    ('SAWMILL_MANAGER', 'REPORTS',       false, true,  false, false),
    -- Sales officer:      - - - R - R CRU R - R
    ('SALES', 'TRANSPORT',               false, true,  false, false),
    ('SALES', 'INVENTORY',               false, true,  false, false),
    ('SALES', 'CUSTOMERS_SALES',         true,  true,  true,  false),
    ('SALES', 'INVOICES_PAYMENTS',       false, true,  false, false),
    ('SALES', 'REPORTS',                 false, true,  false, false),
    -- Accountant:         - - - - R R R CRUA R CRU
    ('ACCOUNTANT', 'PRODUCTION',         false, true,  false, false),
    ('ACCOUNTANT', 'INVENTORY',          false, true,  false, false),
    ('ACCOUNTANT', 'CUSTOMERS_SALES',    false, true,  false, false),
    ('ACCOUNTANT', 'INVOICES_PAYMENTS',  true,  true,  true,  true ),
    ('ACCOUNTANT', 'PROCUREMENT',        false, true,  false, false),
    ('ACCOUNTANT', 'REPORTS',            true,  true,  true,  false),
    -- Purchasing officer: - - - - - R - R CRU R
    ('PURCHASING', 'INVENTORY',          false, true,  false, false),
    ('PURCHASING', 'INVOICES_PAYMENTS',  false, true,  false, false),
    ('PURCHASING', 'PROCUREMENT',        true,  true,  true,  false),
    ('PURCHASING', 'REPORTS',            false, true,  false, false)
    -- Customer (portal): no staff area. Access is limited to its own records (FR-01.22, FR-42).
)
INSERT INTO auth.role_permissions (role_id, area, can_create, can_read, can_update, can_approve)
SELECT ro.id, m.area, m.c, m.r, m.u, m.a
  FROM m
  JOIN auth.roles ro ON ro.code = m.code
ON CONFLICT (role_id, area) DO UPDATE
   SET can_create  = EXCLUDED.can_create,
       can_read    = EXCLUDED.can_read,
       can_update  = EXCLUDED.can_update,
       can_approve = EXCLUDED.can_approve,
       updated_at  = now();

-- Move users from the 6 legacy role codes to their SRS replacements, then deactivate the old codes.
-- AppUserDetailsService only reads active roles, so a deactivated role grants nothing.
WITH map (old_code, new_code) AS (VALUES
    ('MANAGER',            'MANAGEMENT'),
    ('FOREST_OFFICER',     'FORESTRY_SUPERVISOR'),
    ('TRANSPORT_OFFICER',  'TRANSPORT'),
    ('SAWMILL_SUPERVISOR', 'SAWMILL_MANAGER'),
    ('STOREKEEPER',        'YARD_MANAGER'),
    ('SALES_OFFICER',      'SALES')
)
INSERT INTO auth.user_roles (user_id, role_id, assigned_at)
SELECT ur.user_id, n.id, now()
  FROM auth.user_roles ur
  JOIN auth.roles o ON o.id = ur.role_id
  JOIN map        ON map.old_code = o.code
  JOIN auth.roles n ON n.code = map.new_code
ON CONFLICT DO NOTHING;

UPDATE auth.roles
   SET active = false,
       description = 'Legacy role, replaced by the SRS 2.3 role set (2026-12-14). Kept for history only.',
       updated_at = now()
 WHERE code IN ('MANAGER', 'FOREST_OFFICER', 'TRANSPORT_OFFICER', 'SAWMILL_SUPERVISOR', 'STOREKEEPER', 'SALES_OFFICER');


-- -----------------------------------------------------------------------------------------------------
-- FR-05 Felling permit: quota type, volume method, authority, notes, decision reason
-- -----------------------------------------------------------------------------------------------------
ALTER TABLE licence.felling_permits
    ADD COLUMN IF NOT EXISTS quota_type        text NOT NULL DEFAULT 'VOLUME',
    ADD COLUMN IF NOT EXISTS quota_trees       integer,
    ADD COLUMN IF NOT EXISTS volume_method     text,
    ADD COLUMN IF NOT EXISTS issuing_authority text,
    ADD COLUMN IF NOT EXISTS valid_from        date,
    ADD COLUMN IF NOT EXISTS notes             text,
    ADD COLUMN IF NOT EXISTS decision_reason   text;

ALTER TABLE licence.felling_permits
    ADD CONSTRAINT ck_felling_permits_quota_type    CHECK (quota_type IN ('VOLUME', 'TREES')),
    ADD CONSTRAINT ck_felling_permits_volume_method CHECK (volume_method IS NULL OR volume_method IN ('SMALIAN', 'HUBER', 'NEWTON')),
    ADD CONSTRAINT ck_felling_permits_quota_trees   CHECK (quota_trees IS NULL OR quota_trees >= 0);


-- -----------------------------------------------------------------------------------------------------
-- FR-06 Quota tracking: felling entries can be APPROVED or BLOCKED with a code (FR-06.4)
-- A BLOCKED entry never counts as used and has no felled tree.
-- -----------------------------------------------------------------------------------------------------
ALTER TABLE licence.felling_entries
    ADD COLUMN IF NOT EXISTS reference          text,
    ADD COLUMN IF NOT EXISTS log_count          integer,
    ADD COLUMN IF NOT EXISTS remaining_after_m3 numeric(12,3),
    ADD COLUMN IF NOT EXISTS status             text NOT NULL DEFAULT 'APPROVED',
    ADD COLUMN IF NOT EXISTS block_code         text,
    ADD COLUMN IF NOT EXISTS block_reason       text,
    ADD COLUMN IF NOT EXISTS recorded_by        bigint,
    ADD COLUMN IF NOT EXISTS recorded_at        timestamptz NOT NULL DEFAULT now();

ALTER TABLE licence.felling_entries
    ADD CONSTRAINT ck_felling_entries_status     CHECK (status IN ('APPROVED', 'BLOCKED')),
    ADD CONSTRAINT ck_felling_entries_block_code CHECK (block_code IS NULL OR block_code IN
        ('QUOTA_EXCEEDED', 'QUOTA_EXHAUSTED', 'QUOTA_CHANGED', 'PERMIT_NOT_ACTIVE', 'DOCUMENT_EXPIRED', 'INVALID_INPUT')),
    ADD CONSTRAINT ck_felling_entries_blocked    CHECK (status <> 'BLOCKED' OR (block_code IS NOT NULL AND felled_tree_id IS NULL)),
    ADD CONSTRAINT ck_felling_entries_log_count  CHECK (log_count IS NULL OR log_count >= 0),
    ADD CONSTRAINT fk_felling_entries_recorded_by FOREIGN KEY (recorded_by) REFERENCES auth.users (id);

CREATE UNIQUE INDEX IF NOT EXISTS uq_felling_entries_reference ON licence.felling_entries (reference) WHERE reference IS NOT NULL;
CREATE INDEX IF NOT EXISTS ix_felling_entries_recorded_by ON licence.felling_entries (recorded_by);
-- FR-06.2: a permit's entries, newest first.
CREATE INDEX IF NOT EXISTS ix_felling_entries_permit_recorded ON licence.felling_entries (permit_id, recorded_at DESC);


-- -----------------------------------------------------------------------------------------------------
-- FR-08 Transport permit: scope and consignment fields
-- -----------------------------------------------------------------------------------------------------
ALTER TABLE licence.transport_permits
    ADD COLUMN IF NOT EXISTS scope             text NOT NULL DEFAULT 'PER_TRIP',
    ADD COLUMN IF NOT EXISTS consignment_ref   text,
    ADD COLUMN IF NOT EXISTS delivery_note_ref text,
    ADD COLUMN IF NOT EXISTS driver_id         bigint,
    ADD COLUMN IF NOT EXISTS volume_m3         numeric(12,3),
    ADD COLUMN IF NOT EXISTS issued_on         date,
    ADD COLUMN IF NOT EXISTS decision_reason   text;

ALTER TABLE licence.transport_permits
    ADD CONSTRAINT ck_transport_permits_scope CHECK (scope IN ('PER_TRIP', 'PER_CONSIGNMENT')),
    ADD CONSTRAINT fk_transport_permits_driver_id FOREIGN KEY (driver_id) REFERENCES transport.drivers (id);

CREATE INDEX IF NOT EXISTS ix_transport_permits_driver_id ON licence.transport_permits (driver_id);


-- -----------------------------------------------------------------------------------------------------
-- FR-09 Permit documents: review status, category, retention, versions, legal hold
-- "version" is the optimistic-lock column (BaseEntity), so the document revision is doc_revision.
-- -----------------------------------------------------------------------------------------------------
ALTER TABLE licence.permit_documents
    ADD COLUMN IF NOT EXISTS title             text,
    ADD COLUMN IF NOT EXISTS category          text,
    ADD COLUMN IF NOT EXISTS format            text,
    ADD COLUMN IF NOT EXISTS size_bytes        bigint,
    ADD COLUMN IF NOT EXISTS linked_reference  text,
    ADD COLUMN IF NOT EXISTS status            text NOT NULL DEFAULT 'PENDING_REVIEW',
    ADD COLUMN IF NOT EXISTS decision_reason   text,
    ADD COLUMN IF NOT EXISTS uploaded_by       bigint,
    ADD COLUMN IF NOT EXISTS uploaded_at       timestamptz NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS verified_by       bigint,
    ADD COLUMN IF NOT EXISTS verified_at       timestamptz,
    ADD COLUMN IF NOT EXISTS retain_until      date,
    ADD COLUMN IF NOT EXISTS doc_revision      integer NOT NULL DEFAULT 1,
    ADD COLUMN IF NOT EXISTS replaces_id       bigint,
    ADD COLUMN IF NOT EXISTS superseded_by_id  bigint,
    ADD COLUMN IF NOT EXISTS legal_hold        boolean NOT NULL DEFAULT false,
    ADD COLUMN IF NOT EXISTS legal_hold_reason text,
    ADD COLUMN IF NOT EXISTS legal_hold_by     bigint,
    ADD COLUMN IF NOT EXISTS legal_hold_at     timestamptz;

ALTER TABLE licence.permit_documents
    ADD CONSTRAINT ck_permit_documents_status   CHECK (status IN ('PENDING_REVIEW', 'VERIFIED', 'REJECTED', 'REGULATOR_READY')),
    ADD CONSTRAINT ck_permit_documents_category CHECK (category IS NULL OR category IN ('COMPANY_LICENCE', 'FELLING_PERMIT', 'TRANSPORT_PERMIT', 'COMPLIANCE_REPORT')),
    ADD CONSTRAINT ck_permit_documents_format   CHECK (format IS NULL OR format IN ('PDF', 'IMAGE')),
    ADD CONSTRAINT ck_permit_documents_revision CHECK (doc_revision >= 1),
    -- FR-09.2 / BR-07: the uploader cannot verify their own upload.
    ADD CONSTRAINT ck_permit_documents_maker_checker CHECK (verified_by IS NULL OR uploaded_by IS NULL OR verified_by <> uploaded_by),
    -- FR-09.6: a legal hold always carries a reason.
    ADD CONSTRAINT ck_permit_documents_legal_hold CHECK (NOT legal_hold OR legal_hold_reason IS NOT NULL),
    ADD CONSTRAINT fk_permit_documents_uploaded_by      FOREIGN KEY (uploaded_by)      REFERENCES auth.users (id),
    ADD CONSTRAINT fk_permit_documents_verified_by      FOREIGN KEY (verified_by)      REFERENCES auth.users (id),
    ADD CONSTRAINT fk_permit_documents_legal_hold_by    FOREIGN KEY (legal_hold_by)    REFERENCES auth.users (id),
    ADD CONSTRAINT fk_permit_documents_replaces_id      FOREIGN KEY (replaces_id)      REFERENCES licence.permit_documents (id),
    ADD CONSTRAINT fk_permit_documents_superseded_by_id FOREIGN KEY (superseded_by_id) REFERENCES licence.permit_documents (id);

CREATE INDEX IF NOT EXISTS ix_permit_documents_uploaded_by      ON licence.permit_documents (uploaded_by);
CREATE INDEX IF NOT EXISTS ix_permit_documents_verified_by      ON licence.permit_documents (verified_by);
CREATE INDEX IF NOT EXISTS ix_permit_documents_legal_hold_by    ON licence.permit_documents (legal_hold_by);
CREATE INDEX IF NOT EXISTS ix_permit_documents_replaces_id      ON licence.permit_documents (replaces_id);
CREATE INDEX IF NOT EXISTS ix_permit_documents_superseded_by_id ON licence.permit_documents (superseded_by_id);
CREATE INDEX IF NOT EXISTS ix_permit_documents_status           ON licence.permit_documents (status);


-- -----------------------------------------------------------------------------------------------------
-- FR-13 Protected species: status and authority
-- -----------------------------------------------------------------------------------------------------
ALTER TABLE site.protected_species
    ADD COLUMN IF NOT EXISTS status    text NOT NULL DEFAULT 'PROTECTED',
    ADD COLUMN IF NOT EXISTS authority text,
    ADD COLUMN IF NOT EXISTS reason    text;

ALTER TABLE site.protected_species
    ADD CONSTRAINT ck_protected_species_status    CHECK (status IN ('PROTECTED', 'RESTRICTED', 'DELISTED')),
    ADD CONSTRAINT ck_protected_species_authority CHECK (authority IS NULL OR authority IN ('FOREST', 'WILDLIFE', 'OTHER'));

-- Keep the old "active" flag and the new status in step for rows that already exist.
UPDATE site.protected_species SET status = 'DELISTED' WHERE active = false AND status <> 'DELISTED';


-- -----------------------------------------------------------------------------------------------------
-- FR-16 Felled trees: status, measurements, links to permit / lot / team / quota entry, void
-- -----------------------------------------------------------------------------------------------------
ALTER TABLE felling.felled_trees
    ADD COLUMN IF NOT EXISTS permit_id          bigint,
    ADD COLUMN IF NOT EXISTS lot_id             bigint,
    ADD COLUMN IF NOT EXISTS team_id            bigint,
    ADD COLUMN IF NOT EXISTS coordinator_id     bigint,
    ADD COLUMN IF NOT EXISTS actual_length_m    numeric(6,2),
    ADD COLUMN IF NOT EXISTS actual_diameter_cm numeric(6,1),
    ADD COLUMN IF NOT EXISTS log_count          integer,
    ADD COLUMN IF NOT EXISTS remarks            text,
    ADD COLUMN IF NOT EXISTS status             text NOT NULL DEFAULT 'PENDING_LOGS',
    ADD COLUMN IF NOT EXISTS felling_entry_id   bigint,
    ADD COLUMN IF NOT EXISTS void_reason        text,
    ADD COLUMN IF NOT EXISTS voided_by          bigint,
    ADD COLUMN IF NOT EXISTS voided_at          timestamptz;

ALTER TABLE felling.felled_trees
    ADD CONSTRAINT ck_felled_trees_status     CHECK (status IN ('PENDING_LOGS', 'LOGGED', 'VOIDED')),
    ADD CONSTRAINT ck_felled_trees_void       CHECK (status <> 'VOIDED' OR void_reason IS NOT NULL),
    ADD CONSTRAINT ck_felled_trees_log_count  CHECK (log_count IS NULL OR log_count >= 0),
    ADD CONSTRAINT ck_felled_trees_dimensions CHECK ((actual_length_m IS NULL OR actual_length_m > 0) AND (actual_diameter_cm IS NULL OR actual_diameter_cm > 0)),
    ADD CONSTRAINT fk_felled_trees_permit_id        FOREIGN KEY (permit_id)        REFERENCES licence.felling_permits (id),
    ADD CONSTRAINT fk_felled_trees_lot_id           FOREIGN KEY (lot_id)           REFERENCES site.lots (id),
    ADD CONSTRAINT fk_felled_trees_team_id          FOREIGN KEY (team_id)          REFERENCES felling.teams (id),
    ADD CONSTRAINT fk_felled_trees_coordinator_id   FOREIGN KEY (coordinator_id)   REFERENCES auth.users (id),
    ADD CONSTRAINT fk_felled_trees_felling_entry_id FOREIGN KEY (felling_entry_id) REFERENCES licence.felling_entries (id),
    ADD CONSTRAINT fk_felled_trees_voided_by        FOREIGN KEY (voided_by)        REFERENCES auth.users (id);

CREATE INDEX IF NOT EXISTS ix_felled_trees_permit_id      ON felling.felled_trees (permit_id);
CREATE INDEX IF NOT EXISTS ix_felled_trees_lot_id         ON felling.felled_trees (lot_id);
CREATE INDEX IF NOT EXISTS ix_felled_trees_team_id        ON felling.felled_trees (team_id);
CREATE INDEX IF NOT EXISTS ix_felled_trees_coordinator_id ON felling.felled_trees (coordinator_id);
CREATE INDEX IF NOT EXISTS ix_felled_trees_voided_by      ON felling.felled_trees (voided_by);
CREATE UNIQUE INDEX IF NOT EXISTS uq_felled_trees_felling_entry_id ON felling.felled_trees (felling_entry_id) WHERE felling_entry_id IS NOT NULL;


-- -----------------------------------------------------------------------------------------------------
-- FR-18 Equipment usage and labour records: DRAFT -> SUBMITTED -> APPROVED, or VOID (FR-18.1)
-- -----------------------------------------------------------------------------------------------------
ALTER TABLE felling.equipment_usage
    ADD COLUMN IF NOT EXISTS equipment_type text,
    ADD COLUMN IF NOT EXISTS equipment_code text,
    ADD COLUMN IF NOT EXISTS operator_id    bigint,
    ADD COLUMN IF NOT EXISTS started_at     timestamptz,
    ADD COLUMN IF NOT EXISTS ended_at       timestamptz,
    ADD COLUMN IF NOT EXISTS condition      text,
    ADD COLUMN IF NOT EXISTS status         text NOT NULL DEFAULT 'DRAFT',
    ADD COLUMN IF NOT EXISTS return_note    text,
    ADD COLUMN IF NOT EXISTS void_reason    text,
    ADD COLUMN IF NOT EXISTS approved_by    bigint,
    ADD COLUMN IF NOT EXISTS approved_at    timestamptz;

ALTER TABLE felling.equipment_usage
    ADD CONSTRAINT ck_equipment_usage_status CHECK (status IN ('DRAFT', 'SUBMITTED', 'APPROVED', 'VOID')),
    ADD CONSTRAINT ck_equipment_usage_type   CHECK (equipment_type IS NULL OR equipment_type IN
        ('CHAINSAW', 'SKIDDER', 'TRACTOR', 'LOADER', 'CRANE', 'WINCH', 'TRUCK', 'OTHER')),
    ADD CONSTRAINT ck_equipment_usage_times  CHECK (started_at IS NULL OR ended_at IS NULL OR ended_at >= started_at),
    ADD CONSTRAINT ck_equipment_usage_void   CHECK (status <> 'VOID' OR void_reason IS NOT NULL),
    ADD CONSTRAINT ck_equipment_usage_maker_checker CHECK (approved_by IS NULL OR created_by IS NULL OR approved_by <> created_by),
    ADD CONSTRAINT fk_equipment_usage_operator_id FOREIGN KEY (operator_id) REFERENCES finance.workers (id),
    ADD CONSTRAINT fk_equipment_usage_approved_by FOREIGN KEY (approved_by) REFERENCES auth.users (id);

CREATE INDEX IF NOT EXISTS ix_equipment_usage_operator_id ON felling.equipment_usage (operator_id);
CREATE INDEX IF NOT EXISTS ix_equipment_usage_approved_by ON felling.equipment_usage (approved_by);

ALTER TABLE felling.labour_records
    ADD COLUMN IF NOT EXISTS role        text,
    ADD COLUMN IF NOT EXISTS attendance  text,
    ADD COLUMN IF NOT EXISTS started_at  timestamptz,
    ADD COLUMN IF NOT EXISTS ended_at    timestamptz,
    ADD COLUMN IF NOT EXISTS status      text NOT NULL DEFAULT 'DRAFT',
    ADD COLUMN IF NOT EXISTS return_note text,
    ADD COLUMN IF NOT EXISTS void_reason text,
    ADD COLUMN IF NOT EXISTS approved_by bigint,
    ADD COLUMN IF NOT EXISTS approved_at timestamptz;

ALTER TABLE felling.labour_records
    ADD CONSTRAINT ck_labour_records_status     CHECK (status IN ('DRAFT', 'SUBMITTED', 'APPROVED', 'VOID')),
    ADD CONSTRAINT ck_labour_records_attendance CHECK (attendance IS NULL OR attendance IN ('PRESENT', 'HALF_DAY', 'ABSENT', 'LEAVE')),
    ADD CONSTRAINT ck_labour_records_times      CHECK (started_at IS NULL OR ended_at IS NULL OR ended_at >= started_at),
    ADD CONSTRAINT ck_labour_records_void       CHECK (status <> 'VOID' OR void_reason IS NOT NULL),
    ADD CONSTRAINT ck_labour_records_maker_checker CHECK (approved_by IS NULL OR created_by IS NULL OR approved_by <> created_by),
    ADD CONSTRAINT fk_labour_records_approved_by FOREIGN KEY (approved_by) REFERENCES auth.users (id);

CREATE INDEX IF NOT EXISTS ix_labour_records_approved_by ON felling.labour_records (approved_by);


-- -----------------------------------------------------------------------------------------------------
-- FR-22 Arrival and reconciliation: counts and investigation category
-- (The frontend's trip-level status IN_TRANSIT / ARRIVED_PENDING / DISCREPANCY_FLAGGED /
--  RECONCILED_MATCHED is derived in the response DTO from trip + reconciliation; no column needed.)
-- -----------------------------------------------------------------------------------------------------
ALTER TABLE transport.reconciliations
    ADD COLUMN IF NOT EXISTS loaded_logs            integer,
    ADD COLUMN IF NOT EXISTS received_logs          integer,
    ADD COLUMN IF NOT EXISTS missing_logs           integer,
    ADD COLUMN IF NOT EXISTS investigation_category text,
    ADD COLUMN IF NOT EXISTS investigation_note     text;

ALTER TABLE transport.reconciliations
    ADD CONSTRAINT ck_reconciliations_investigation_category CHECK (investigation_category IS NULL OR investigation_category IN
        ('MISSING_IN_TRANSIT', 'QR_DAMAGED', 'VOLUME_MISMATCH', 'OTHER')),
    ADD CONSTRAINT ck_reconciliations_counts CHECK (
        (loaded_logs IS NULL OR loaded_logs >= 0) AND (received_logs IS NULL OR received_logs >= 0) AND (missing_logs IS NULL OR missing_logs >= 0));


-- -----------------------------------------------------------------------------------------------------
-- FR-24 Log receiving: SRS / frontend statuses Pending, In Progress, Completed + expected / rejected
-- DRAFT and CONFIRMED stay valid so the current FR-24 code keeps working until it is moved over.
-- -----------------------------------------------------------------------------------------------------
ALTER TABLE sawmill.log_receipts
    ADD COLUMN IF NOT EXISTS logs_expected integer,
    ADD COLUMN IF NOT EXISTS logs_rejected integer;

ALTER TABLE sawmill.log_receipts
    DROP CONSTRAINT IF EXISTS ck_log_receipts_status,
    ADD CONSTRAINT ck_log_receipts_status CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED', 'DRAFT', 'CONFIRMED')),
    ADD CONSTRAINT ck_log_receipts_counts CHECK ((logs_expected IS NULL OR logs_expected >= 0) AND (logs_rejected IS NULL OR logs_rejected >= 0));


-- -----------------------------------------------------------------------------------------------------
-- FR-25 Processing orders: add PLANNED (SRS), cancel reason, location, operator, draft step
-- NOT_STARTED stays valid: the frontend type still shows "Not Started".
-- -----------------------------------------------------------------------------------------------------
ALTER TABLE sawmill.processing_orders
    ADD COLUMN IF NOT EXISTS location_id   bigint,
    ADD COLUMN IF NOT EXISTS operator_id   bigint,
    ADD COLUMN IF NOT EXISTS draft_step    smallint,
    ADD COLUMN IF NOT EXISTS cancel_reason text;

ALTER TABLE sawmill.processing_orders
    DROP CONSTRAINT IF EXISTS ck_processing_orders_status,
    ADD CONSTRAINT ck_processing_orders_status CHECK (status IN ('DRAFT', 'PLANNED', 'NOT_STARTED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    -- FR-25.4 "cancel with a reason": ProcessingOrderService.cancel must call requireReason(body) and
    -- store cancel_reason; add CHECK (status <> 'CANCELLED' OR cancel_reason IS NOT NULL) after that.
    ADD CONSTRAINT fk_processing_orders_location_id FOREIGN KEY (location_id) REFERENCES inventory.locations (id),
    ADD CONSTRAINT fk_processing_orders_operator_id FOREIGN KEY (operator_id) REFERENCES auth.users (id);

CREATE INDEX IF NOT EXISTS ix_processing_orders_location_id ON sawmill.processing_orders (location_id);
CREATE INDEX IF NOT EXISTS ix_processing_orders_operator_id ON sawmill.processing_orders (operator_id);


-- -----------------------------------------------------------------------------------------------------
-- FR-28 Quality grading: inspection status, grade values, link to the production order and batch
-- -----------------------------------------------------------------------------------------------------
ALTER TABLE sawmill.quality_inspections
    ADD COLUMN IF NOT EXISTS status              text NOT NULL DEFAULT 'DRAFT',
    ADD COLUMN IF NOT EXISTS processing_order_id bigint,
    ADD COLUMN IF NOT EXISTS batch_no            text,
    ADD COLUMN IF NOT EXISTS isolated_volume_m3  numeric(12,3),
    ADD COLUMN IF NOT EXISTS submitted_at        timestamptz;

ALTER TABLE sawmill.quality_inspections
    ADD CONSTRAINT ck_quality_inspections_status CHECK (status IN ('DRAFT', 'PENDING', 'PASSED', 'REJECTED')),
    ADD CONSTRAINT ck_quality_inspections_grade  CHECK (grade_assigned IS NULL OR grade_assigned IN ('A', 'B', 'C', 'REJECTED', 'NOT_GRADED')),
    ADD CONSTRAINT ck_quality_inspections_isolated CHECK (isolated_volume_m3 IS NULL OR isolated_volume_m3 >= 0),
    ADD CONSTRAINT fk_quality_inspections_processing_order_id FOREIGN KEY (processing_order_id) REFERENCES sawmill.processing_orders (id);

CREATE INDEX IF NOT EXISTS ix_quality_inspections_processing_order_id ON sawmill.quality_inspections (processing_order_id);
CREATE INDEX IF NOT EXISTS ix_quality_inspections_status ON sawmill.quality_inspections (status);


-- -----------------------------------------------------------------------------------------------------
-- FR-32 Stock take: count status values, threshold, decision reason; adjustment types
-- -----------------------------------------------------------------------------------------------------
ALTER TABLE inventory.stock_take_counts
    ADD COLUMN IF NOT EXISTS min_threshold_m3 numeric(12,3),
    ADD COLUMN IF NOT EXISTS decision_reason  text;

ALTER TABLE inventory.stock_take_counts
    ADD CONSTRAINT ck_stock_take_counts_status CHECK (status IS NULL OR status IN ('LOW_STOCK', 'VARIANCE', 'MATCHED', 'PENDING_APPROVAL'));

-- SRS FR-32 names WRITE_OFF_SHRINKAGE / COUNT_CORRECTION / DAMAGE_SCRAP; the frontend sends
-- COUNT_CORRECTION / DAMAGE_WRITE_OFF / FOUND_STOCK. Both sets are allowed until the owner picks one.
ALTER TABLE inventory.stock_adjustments
    ADD CONSTRAINT ck_stock_adjustments_type CHECK (type IS NULL OR type IN
        ('WRITE_OFF_SHRINKAGE', 'COUNT_CORRECTION', 'DAMAGE_SCRAP', 'DAMAGE_WRITE_OFF', 'FOUND_STOCK'));


-- -----------------------------------------------------------------------------------------------------
-- FR-36 Quotations: SRS adds PENDING_APPROVAL, ACCEPTED, REJECTED. PENDING and CONVERTED stay
-- (the frontend still shows "Pending" and "Converted").
-- -----------------------------------------------------------------------------------------------------
ALTER TABLE sales.quotations
    ADD COLUMN IF NOT EXISTS decision_reason text,
    ADD COLUMN IF NOT EXISTS approved_at     timestamptz;

ALTER TABLE sales.quotations
    DROP CONSTRAINT IF EXISTS ck_quotations_status,
    ADD CONSTRAINT ck_quotations_status CHECK (status IN
        ('DRAFT', 'PENDING', 'PENDING_APPROVAL', 'APPROVED', 'SENT', 'ACCEPTED', 'EXPIRED', 'REJECTED', 'CONVERTED'));


-- -----------------------------------------------------------------------------------------------------
-- FR-43 Export sales and documents
-- -----------------------------------------------------------------------------------------------------
ALTER TABLE sales.export_sales
    ADD COLUMN IF NOT EXISTS order_date      date,
    ADD COLUMN IF NOT EXISTS dispatch_date   date,
    ADD COLUMN IF NOT EXISTS species_id      bigint,
    ADD COLUMN IF NOT EXISTS grade           text,
    ADD COLUMN IF NOT EXISTS approved_by     bigint,
    ADD COLUMN IF NOT EXISTS approved_at     timestamptz,
    ADD COLUMN IF NOT EXISTS decision_reason text;

ALTER TABLE sales.export_sales
    ADD CONSTRAINT ck_export_sales_doc_status CHECK (doc_status IS NULL OR doc_status IN ('MISSING', 'PENDING', 'APPROVED')),
    ADD CONSTRAINT ck_export_sales_currency   CHECK (currency IS NULL OR currency IN ('USD', 'EUR', 'GBP', 'AUD', 'LKR')),
    ADD CONSTRAINT ck_export_sales_grade      CHECK (grade IS NULL OR grade IN ('A', 'B', 'C', 'REJECTED', 'NOT_GRADED')),
    ADD CONSTRAINT ck_export_sales_maker_checker CHECK (approved_by IS NULL OR created_by IS NULL OR approved_by <> created_by),
    ADD CONSTRAINT fk_export_sales_species_id  FOREIGN KEY (species_id)  REFERENCES admin.species (id),
    ADD CONSTRAINT fk_export_sales_approved_by FOREIGN KEY (approved_by) REFERENCES auth.users (id);

CREATE INDEX IF NOT EXISTS ix_export_sales_species_id  ON sales.export_sales (species_id);
CREATE INDEX IF NOT EXISTS ix_export_sales_approved_by ON sales.export_sales (approved_by);

ALTER TABLE sales.export_documents
    ADD COLUMN IF NOT EXISTS status      text NOT NULL DEFAULT 'MISSING',
    ADD COLUMN IF NOT EXISTS verified_at timestamptz,
    ADD COLUMN IF NOT EXISTS expires_on  date;

ALTER TABLE sales.export_documents ALTER COLUMN verification SET DEFAULT 'UNVERIFIED';

ALTER TABLE sales.export_documents
    ADD CONSTRAINT ck_export_documents_status       CHECK (status IN ('MISSING', 'PENDING', 'READY')),
    ADD CONSTRAINT ck_export_documents_verification CHECK (verification IS NULL OR verification IN ('UNVERIFIED', 'VERIFIED', 'DEFECTIVE')),
    -- FR-43.2: a DEFECTIVE document always says why.
    ADD CONSTRAINT ck_export_documents_defect       CHECK (verification IS DISTINCT FROM 'DEFECTIVE' OR defect_note IS NOT NULL);


-- -----------------------------------------------------------------------------------------------------
-- FR-44 Suppliers and purchase orders
-- Supplier: SRS ACTIVE / ON_HOLD / BLOCKED; frontend Active / Inactive. PENDING and APPROVED stay
-- valid for the current code. Purchase order: SRS lifecycle added, existing values kept.
-- -----------------------------------------------------------------------------------------------------
ALTER TABLE procurement.suppliers
    DROP CONSTRAINT IF EXISTS ck_suppliers_status,
    ADD CONSTRAINT ck_suppliers_status   CHECK (status IN ('PENDING', 'APPROVED', 'ACTIVE', 'ON_HOLD', 'BLOCKED', 'INACTIVE')),
    ADD CONSTRAINT ck_suppliers_category CHECK (category IS NULL OR category IN ('LOGS', 'CONSUMABLES', 'SPARES', 'SERVICES', 'TRANSPORT')),
    ADD CONSTRAINT ck_suppliers_rating   CHECK (rating IS NULL OR rating BETWEEN 1 AND 5),
    -- FR-44.1: blocking needs a reason.
    ADD CONSTRAINT ck_suppliers_block    CHECK (status <> 'BLOCKED' OR block_reason IS NOT NULL);

ALTER TABLE procurement.purchase_orders
    ADD COLUMN IF NOT EXISTS sent_at         timestamptz,
    ADD COLUMN IF NOT EXISTS decision_reason text;

ALTER TABLE procurement.purchase_orders
    DROP CONSTRAINT IF EXISTS ck_purchase_orders_status,
    ADD CONSTRAINT ck_purchase_orders_status CHECK (status IN
        ('DRAFT', 'PENDING', 'PENDING_APPROVAL', 'APPROVED', 'SENT', 'PARTLY_RECEIVED', 'RECEIVED', 'COMPLETED', 'CLOSED', 'CANCELLED'));


-- -----------------------------------------------------------------------------------------------------
-- FR-55 Report runs: SRS uses DONE; DELIVERED stays for the frontend and scheduled e-mails.
-- -----------------------------------------------------------------------------------------------------
ALTER TABLE reporting.report_runs
    DROP CONSTRAINT IF EXISTS ck_report_runs_status,
    ADD CONSTRAINT ck_report_runs_status CHECK (status IN ('QUEUED', 'RUNNING', 'DONE', 'DELIVERED', 'FAILED'));


-- -----------------------------------------------------------------------------------------------------
-- FR-56 Notifications: level critical / warn / ok / info (stored in "severity"; case-insensitive
-- so the API can return upper-case codes and the frontend can show lower-case ones).
-- -----------------------------------------------------------------------------------------------------
ALTER TABLE admin.notifications
    ADD COLUMN IF NOT EXISTS module text,
    ADD COLUMN IF NOT EXISTS event  text;

ALTER TABLE admin.notifications
    ADD CONSTRAINT ck_notifications_severity CHECK (severity IS NULL OR lower(severity) IN ('critical', 'warn', 'ok', 'info'));


-- -----------------------------------------------------------------------------------------------------
-- FR-58 Backups: type AUTO / MANUAL / SAFETY and a readable code
-- -----------------------------------------------------------------------------------------------------
ALTER TABLE admin.backups
    ADD COLUMN IF NOT EXISTS code text;

ALTER TABLE admin.backups
    ADD CONSTRAINT ck_backups_type CHECK (type IS NULL OR type IN ('AUTO', 'MANUAL', 'SAFETY'));

CREATE UNIQUE INDEX IF NOT EXISTS uq_backups_code ON admin.backups (code) WHERE code IS NOT NULL;


-- =====================================================================================================
-- Held back on purpose (needs a decision from the leads / owner; see the review document):
--   1. ADMIN: SRS 3.2 gives CRU on users-settings and R everywhere else. 0970 gives full CRUA in all
--      areas, and ApplicationIntegrationTest + DevDataSeeder rely on that to create licences, permits
--      and work orders. To apply SRS 3.2 exactly, change the tests to use the matching roles first,
--      then run:
--        UPDATE auth.role_permissions rp SET can_create = (rp.area = 'USERS_SETTINGS'),
--               can_update = (rp.area = 'USERS_SETTINGS'), can_approve = false, can_read = true
--          FROM auth.roles r WHERE r.id = rp.role_id AND r.code = 'ADMIN';
--   2. AUDITOR: SRS 3.2 shows no users-settings access, but master data (species, locations) lives
--      in that area and every screen needs to read it for drop-downs. Kept as read until the owner
--      decides whether master-data reads move to "open to every signed-in user" (SRS 3.1 list).
-- =====================================================================================================
