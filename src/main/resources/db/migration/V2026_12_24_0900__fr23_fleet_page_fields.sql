-- FR-23: the fields the vehicles and drivers page records.
ALTER TABLE transport.vehicles
    ADD COLUMN capacity_label           text,
    ADD COLUMN capacity_tons            numeric(8,2),
    ADD COLUMN assigned_driver_id       bigint,
    ADD COLUMN current_odometer_km      integer,
    ADD COLUMN last_service_odometer_km integer,
    ADD COLUMN next_service_due_km      integer,
    ADD COLUMN depot_location           text;
-- One vehicle per driver (the page keeps the link both ways; it is stored once, here).
CREATE UNIQUE INDEX uq_vehicles_assigned_driver ON transport.vehicles (assigned_driver_id) WHERE assigned_driver_id IS NOT NULL;

ALTER TABLE transport.drivers
    ADD COLUMN nic_or_employee_id text,
    ADD COLUMN licence_class      text;

ALTER TABLE transport.fuel_logs
    ADD COLUMN driver_id            bigint,
    ADD COLUMN trip_ref             text,
    ADD COLUMN previous_odometer_km integer,
    ADD COLUMN station_notes        text;

ALTER TABLE transport.maintenance_logs
    ADD COLUMN driver_id           bigint,
    ADD COLUMN next_service_due_km integer,
    ADD COLUMN workshop_invoice_no text;
