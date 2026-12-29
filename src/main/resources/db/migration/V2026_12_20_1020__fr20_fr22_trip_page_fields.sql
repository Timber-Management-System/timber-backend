-- FR-20 Trips and FR-22 Arrival and reconciliation: what the trips, dispatch and reconciliation pages need.
--   trips: the expected arrival, who dispatched it, and the arrival details (receiver, odometer, note, on time).
--   trip_logs: when and by whom each log was scanned in at the sawmill.
--   trip_checkpoints: the route steps ORIGIN -> CHECKPOINT_1 -> CHECKPOINT_2 -> DESTINATION, each PENDING, ACTIVE
--   (the next one to pass) or PASSED, with the officer, GPS and a note.

ALTER TABLE transport.trips
    ADD COLUMN IF NOT EXISTS eta_at           timestamptz,
    ADD COLUMN IF NOT EXISTS dispatched_by    bigint REFERENCES auth.users (id),
    ADD COLUMN IF NOT EXISTS sawmill_receiver text,
    ADD COLUMN IF NOT EXISTS odometer_km      integer,
    ADD COLUMN IF NOT EXISTS arrival_note     text,
    ADD COLUMN IF NOT EXISTS on_time          boolean;

ALTER TABLE transport.trips
    ADD CONSTRAINT ck_trips_odometer CHECK (odometer_km IS NULL OR odometer_km >= 0),
    ADD CONSTRAINT ck_trips_times    CHECK (arrived_at IS NULL OR departed_at IS NULL OR arrived_at >= departed_at);

CREATE INDEX IF NOT EXISTS ix_trips_dispatched_by ON transport.trips (dispatched_by);
CREATE INDEX IF NOT EXISTS ix_trips_status ON transport.trips (status);

ALTER TABLE transport.trip_logs
    ADD COLUMN IF NOT EXISTS scanned_at timestamptz,
    ADD COLUMN IF NOT EXISTS scanned_by text;

-- A log is listed once per trip.
CREATE UNIQUE INDEX IF NOT EXISTS uq_trip_logs_trip_log ON transport.trip_logs (trip_id, log_id);

ALTER TABLE transport.trip_checkpoints
    ADD COLUMN IF NOT EXISTS step_no      integer,
    ADD COLUMN IF NOT EXISTS kind         text,
    ADD COLUMN IF NOT EXISTS location     text,
    ADD COLUMN IF NOT EXISTS status       text NOT NULL DEFAULT 'PENDING',
    ADD COLUMN IF NOT EXISTS officer_name text,
    ADD COLUMN IF NOT EXISTS gps_coords   text,
    ADD COLUMN IF NOT EXISTS note         text;

ALTER TABLE transport.trip_checkpoints
    ADD CONSTRAINT ck_trip_checkpoints_kind   CHECK (kind IS NULL OR kind IN ('ORIGIN', 'CHECKPOINT_1', 'CHECKPOINT_2', 'DESTINATION')),
    ADD CONSTRAINT ck_trip_checkpoints_status CHECK (status IN ('PENDING', 'ACTIVE', 'PASSED')),
    ADD CONSTRAINT ck_trip_checkpoints_step   CHECK (step_no IS NULL OR step_no >= 1);

CREATE UNIQUE INDEX IF NOT EXISTS uq_trip_checkpoints_trip_step ON transport.trip_checkpoints (trip_id, step_no) WHERE step_no IS NOT NULL;

-- FR-22: the name the reconciliation was submitted under (the sawmill clerk at the desk).
ALTER TABLE transport.reconciliations
    ADD COLUMN IF NOT EXISTS submitted_by text;
