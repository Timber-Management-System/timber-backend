-- Foreign keys for every table, plus an index on each foreign key column (PostgreSQL does not add one itself).

-- admin.audit_log
ALTER TABLE admin.audit_log ADD CONSTRAINT fk_audit_log_user_id FOREIGN KEY (user_id) REFERENCES auth.users (id);
CREATE INDEX ix_audit_log_user_id ON admin.audit_log (user_id);

-- admin.notifications
ALTER TABLE admin.notifications ADD CONSTRAINT fk_notifications_user_id FOREIGN KEY (user_id) REFERENCES auth.users (id);
CREATE INDEX ix_notifications_user_id ON admin.notifications (user_id);

-- auth.role_permissions
ALTER TABLE auth.role_permissions ADD CONSTRAINT fk_role_permissions_role_id FOREIGN KEY (role_id) REFERENCES auth.roles (id);
CREATE INDEX ix_role_permissions_role_id ON auth.role_permissions (role_id);

-- auth.users
ALTER TABLE auth.users ADD CONSTRAINT fk_users_customer_id FOREIGN KEY (customer_id) REFERENCES sales.customers (id);
CREATE INDEX ix_users_customer_id ON auth.users (customer_id);

-- auth.user_mfa
ALTER TABLE auth.user_mfa ADD CONSTRAINT fk_user_mfa_user_id FOREIGN KEY (user_id) REFERENCES auth.users (id);
CREATE INDEX ix_user_mfa_user_id ON auth.user_mfa (user_id);

-- auth.trusted_devices
ALTER TABLE auth.trusted_devices ADD CONSTRAINT fk_trusted_devices_user_id FOREIGN KEY (user_id) REFERENCES auth.users (id);
CREATE INDEX ix_trusted_devices_user_id ON auth.trusted_devices (user_id);

-- auth.password_history
ALTER TABLE auth.password_history ADD CONSTRAINT fk_password_history_user_id FOREIGN KEY (user_id) REFERENCES auth.users (id);
CREATE INDEX ix_password_history_user_id ON auth.password_history (user_id);

-- auth.password_reset_tokens
ALTER TABLE auth.password_reset_tokens ADD CONSTRAINT fk_password_reset_tokens_user_id FOREIGN KEY (user_id) REFERENCES auth.users (id);
CREATE INDEX ix_password_reset_tokens_user_id ON auth.password_reset_tokens (user_id);

-- auth.login_attempts
ALTER TABLE auth.login_attempts ADD CONSTRAINT fk_login_attempts_user_id FOREIGN KEY (user_id) REFERENCES auth.users (id);
CREATE INDEX ix_login_attempts_user_id ON auth.login_attempts (user_id);

-- licence.licence_documents
ALTER TABLE licence.licence_documents ADD CONSTRAINT fk_licence_documents_licence_id FOREIGN KEY (licence_id) REFERENCES licence.company_licences (id);
CREATE INDEX ix_licence_documents_licence_id ON licence.licence_documents (licence_id);
ALTER TABLE licence.licence_documents ADD CONSTRAINT fk_licence_documents_file_id FOREIGN KEY (file_id) REFERENCES admin.files (id);
CREATE INDEX ix_licence_documents_file_id ON licence.licence_documents (file_id);

-- licence.permit_documents
ALTER TABLE licence.permit_documents ADD CONSTRAINT fk_permit_documents_file_id FOREIGN KEY (file_id) REFERENCES admin.files (id);
CREATE INDEX ix_permit_documents_file_id ON licence.permit_documents (file_id);

-- licence.felling_permits
ALTER TABLE licence.felling_permits ADD CONSTRAINT fk_felling_permits_licence_id FOREIGN KEY (licence_id) REFERENCES licence.company_licences (id);
CREATE INDEX ix_felling_permits_licence_id ON licence.felling_permits (licence_id);
ALTER TABLE licence.felling_permits ADD CONSTRAINT fk_felling_permits_site_id FOREIGN KEY (site_id) REFERENCES site.sites (id);
CREATE INDEX ix_felling_permits_site_id ON licence.felling_permits (site_id);

-- licence.transport_permits
ALTER TABLE licence.transport_permits ADD CONSTRAINT fk_transport_permits_felling_permit_id FOREIGN KEY (felling_permit_id) REFERENCES licence.felling_permits (id);
CREATE INDEX ix_transport_permits_felling_permit_id ON licence.transport_permits (felling_permit_id);
ALTER TABLE licence.transport_permits ADD CONSTRAINT fk_transport_permits_vehicle_id FOREIGN KEY (vehicle_id) REFERENCES transport.vehicles (id);
CREATE INDEX ix_transport_permits_vehicle_id ON licence.transport_permits (vehicle_id);

-- licence.transport_permit_logs
ALTER TABLE licence.transport_permit_logs ADD CONSTRAINT fk_transport_permit_logs_transport_permit_id FOREIGN KEY (transport_permit_id) REFERENCES licence.transport_permits (id);
CREATE INDEX ix_transport_permit_logs_transport_permit_id ON licence.transport_permit_logs (transport_permit_id);
ALTER TABLE licence.transport_permit_logs ADD CONSTRAINT fk_transport_permit_logs_log_id FOREIGN KEY (log_id) REFERENCES felling.logs (id);
CREATE INDEX ix_transport_permit_logs_log_id ON licence.transport_permit_logs (log_id);

-- licence.permit_lots
ALTER TABLE licence.permit_lots ADD CONSTRAINT fk_permit_lots_permit_id FOREIGN KEY (permit_id) REFERENCES licence.felling_permits (id);
CREATE INDEX ix_permit_lots_permit_id ON licence.permit_lots (permit_id);
ALTER TABLE licence.permit_lots ADD CONSTRAINT fk_permit_lots_lot_id FOREIGN KEY (lot_id) REFERENCES site.lots (id);
CREATE INDEX ix_permit_lots_lot_id ON licence.permit_lots (lot_id);

-- licence.permit_species_quotas
ALTER TABLE licence.permit_species_quotas ADD CONSTRAINT fk_permit_species_quotas_permit_id FOREIGN KEY (permit_id) REFERENCES licence.felling_permits (id);
CREATE INDEX ix_permit_species_quotas_permit_id ON licence.permit_species_quotas (permit_id);
ALTER TABLE licence.permit_species_quotas ADD CONSTRAINT fk_permit_species_quotas_species_id FOREIGN KEY (species_id) REFERENCES admin.species (id);
CREATE INDEX ix_permit_species_quotas_species_id ON licence.permit_species_quotas (species_id);

-- licence.permit_amendments
ALTER TABLE licence.permit_amendments ADD CONSTRAINT fk_permit_amendments_permit_id FOREIGN KEY (permit_id) REFERENCES licence.felling_permits (id);
CREATE INDEX ix_permit_amendments_permit_id ON licence.permit_amendments (permit_id);

-- licence.felling_entries
ALTER TABLE licence.felling_entries ADD CONSTRAINT fk_felling_entries_permit_id FOREIGN KEY (permit_id) REFERENCES licence.felling_permits (id);
CREATE INDEX ix_felling_entries_permit_id ON licence.felling_entries (permit_id);
ALTER TABLE licence.felling_entries ADD CONSTRAINT fk_felling_entries_species_id FOREIGN KEY (species_id) REFERENCES admin.species (id);
CREATE INDEX ix_felling_entries_species_id ON licence.felling_entries (species_id);

-- site.replanting_records
ALTER TABLE site.replanting_records ADD CONSTRAINT fk_replanting_records_site_id FOREIGN KEY (site_id) REFERENCES site.sites (id);
CREATE INDEX ix_replanting_records_site_id ON site.replanting_records (site_id);
ALTER TABLE site.replanting_records ADD CONSTRAINT fk_replanting_records_lot_id FOREIGN KEY (lot_id) REFERENCES site.lots (id);
CREATE INDEX ix_replanting_records_lot_id ON site.replanting_records (lot_id);
ALTER TABLE site.replanting_records ADD CONSTRAINT fk_replanting_records_species_id FOREIGN KEY (species_id) REFERENCES admin.species (id);
CREATE INDEX ix_replanting_records_species_id ON site.replanting_records (species_id);

-- site.lots
ALTER TABLE site.lots ADD CONSTRAINT fk_lots_site_id FOREIGN KEY (site_id) REFERENCES site.sites (id);
CREATE INDEX ix_lots_site_id ON site.lots (site_id);

-- site.trees
ALTER TABLE site.trees ADD CONSTRAINT fk_trees_lot_id FOREIGN KEY (lot_id) REFERENCES site.lots (id);
CREATE INDEX ix_trees_lot_id ON site.trees (lot_id);
ALTER TABLE site.trees ADD CONSTRAINT fk_trees_species_id FOREIGN KEY (species_id) REFERENCES admin.species (id);
CREATE INDEX ix_trees_species_id ON site.trees (species_id);

-- site.tree_approval_events
ALTER TABLE site.tree_approval_events ADD CONSTRAINT fk_tree_approval_events_tree_id FOREIGN KEY (tree_id) REFERENCES site.trees (id);
CREATE INDEX ix_tree_approval_events_tree_id ON site.tree_approval_events (tree_id);

-- site.protected_species_events
ALTER TABLE site.protected_species_events ADD CONSTRAINT fk_protected_species_events_tree_id FOREIGN KEY (tree_id) REFERENCES site.trees (id);
CREATE INDEX ix_protected_species_events_tree_id ON site.protected_species_events (tree_id);
ALTER TABLE site.protected_species_events ADD CONSTRAINT fk_protected_species_events_protected_species_id FOREIGN KEY (protected_species_id) REFERENCES site.protected_species (id);
CREATE INDEX ix_protected_species_events_protected_species_id ON site.protected_species_events (protected_species_id);

-- felling.teams
ALTER TABLE felling.teams ADD CONSTRAINT fk_teams_leader_user_id FOREIGN KEY (leader_user_id) REFERENCES auth.users (id);
CREATE INDEX ix_teams_leader_user_id ON felling.teams (leader_user_id);

-- felling.labour_records
ALTER TABLE felling.labour_records ADD CONSTRAINT fk_labour_records_work_order_id FOREIGN KEY (work_order_id) REFERENCES felling.work_orders (id);
CREATE INDEX ix_labour_records_work_order_id ON felling.labour_records (work_order_id);
ALTER TABLE felling.labour_records ADD CONSTRAINT fk_labour_records_worker_id FOREIGN KEY (worker_id) REFERENCES finance.workers (id);
CREATE INDEX ix_labour_records_worker_id ON felling.labour_records (worker_id);

-- felling.equipment_usage
ALTER TABLE felling.equipment_usage ADD CONSTRAINT fk_equipment_usage_work_order_id FOREIGN KEY (work_order_id) REFERENCES felling.work_orders (id);
CREATE INDEX ix_equipment_usage_work_order_id ON felling.equipment_usage (work_order_id);

-- felling.field_sync_entries
ALTER TABLE felling.field_sync_entries ADD CONSTRAINT fk_field_sync_entries_user_id FOREIGN KEY (user_id) REFERENCES auth.users (id);
CREATE INDEX ix_field_sync_entries_user_id ON felling.field_sync_entries (user_id);

-- felling.work_orders
ALTER TABLE felling.work_orders ADD CONSTRAINT fk_work_orders_permit_id FOREIGN KEY (permit_id) REFERENCES licence.felling_permits (id);
CREATE INDEX ix_work_orders_permit_id ON felling.work_orders (permit_id);
ALTER TABLE felling.work_orders ADD CONSTRAINT fk_work_orders_site_id FOREIGN KEY (site_id) REFERENCES site.sites (id);
CREATE INDEX ix_work_orders_site_id ON felling.work_orders (site_id);
ALTER TABLE felling.work_orders ADD CONSTRAINT fk_work_orders_team_id FOREIGN KEY (team_id) REFERENCES felling.teams (id);
CREATE INDEX ix_work_orders_team_id ON felling.work_orders (team_id);

-- felling.work_order_trees
ALTER TABLE felling.work_order_trees ADD CONSTRAINT fk_work_order_trees_work_order_id FOREIGN KEY (work_order_id) REFERENCES felling.work_orders (id);
CREATE INDEX ix_work_order_trees_work_order_id ON felling.work_order_trees (work_order_id);
ALTER TABLE felling.work_order_trees ADD CONSTRAINT fk_work_order_trees_tree_id FOREIGN KEY (tree_id) REFERENCES site.trees (id);
CREATE INDEX ix_work_order_trees_tree_id ON felling.work_order_trees (tree_id);

-- felling.work_order_equipment
ALTER TABLE felling.work_order_equipment ADD CONSTRAINT fk_work_order_equipment_work_order_id FOREIGN KEY (work_order_id) REFERENCES felling.work_orders (id);
CREATE INDEX ix_work_order_equipment_work_order_id ON felling.work_order_equipment (work_order_id);

-- felling.work_order_events
ALTER TABLE felling.work_order_events ADD CONSTRAINT fk_work_order_events_work_order_id FOREIGN KEY (work_order_id) REFERENCES felling.work_orders (id);
CREATE INDEX ix_work_order_events_work_order_id ON felling.work_order_events (work_order_id);

-- felling.felled_trees
ALTER TABLE felling.felled_trees ADD CONSTRAINT fk_felled_trees_work_order_id FOREIGN KEY (work_order_id) REFERENCES felling.work_orders (id);
CREATE INDEX ix_felled_trees_work_order_id ON felling.felled_trees (work_order_id);
ALTER TABLE felling.felled_trees ADD CONSTRAINT fk_felled_trees_species_id FOREIGN KEY (species_id) REFERENCES admin.species (id);
CREATE INDEX ix_felled_trees_species_id ON felling.felled_trees (species_id);

-- felling.logs
ALTER TABLE felling.logs ADD CONSTRAINT fk_logs_felled_tree_id FOREIGN KEY (felled_tree_id) REFERENCES felling.felled_trees (id);
CREATE INDEX ix_logs_felled_tree_id ON felling.logs (felled_tree_id);
ALTER TABLE felling.logs ADD CONSTRAINT fk_logs_species_id FOREIGN KEY (species_id) REFERENCES admin.species (id);
CREATE INDEX ix_logs_species_id ON felling.logs (species_id);

-- felling.safety_incidents
ALTER TABLE felling.safety_incidents ADD CONSTRAINT fk_safety_incidents_work_order_id FOREIGN KEY (work_order_id) REFERENCES felling.work_orders (id);
CREATE INDEX ix_safety_incidents_work_order_id ON felling.safety_incidents (work_order_id);

-- felling.safety_incident_events
ALTER TABLE felling.safety_incident_events ADD CONSTRAINT fk_safety_incident_events_incident_id FOREIGN KEY (incident_id) REFERENCES felling.safety_incidents (id);
CREATE INDEX ix_safety_incident_events_incident_id ON felling.safety_incident_events (incident_id);

-- transport.drivers
ALTER TABLE transport.drivers ADD CONSTRAINT fk_drivers_user_id FOREIGN KEY (user_id) REFERENCES auth.users (id);
CREATE INDEX ix_drivers_user_id ON transport.drivers (user_id);

-- transport.fuel_logs
ALTER TABLE transport.fuel_logs ADD CONSTRAINT fk_fuel_logs_vehicle_id FOREIGN KEY (vehicle_id) REFERENCES transport.vehicles (id);
CREATE INDEX ix_fuel_logs_vehicle_id ON transport.fuel_logs (vehicle_id);
ALTER TABLE transport.fuel_logs ADD CONSTRAINT fk_fuel_logs_trip_id FOREIGN KEY (trip_id) REFERENCES transport.trips (id);
CREATE INDEX ix_fuel_logs_trip_id ON transport.fuel_logs (trip_id);

-- transport.maintenance_logs
ALTER TABLE transport.maintenance_logs ADD CONSTRAINT fk_maintenance_logs_vehicle_id FOREIGN KEY (vehicle_id) REFERENCES transport.vehicles (id);
CREATE INDEX ix_maintenance_logs_vehicle_id ON transport.maintenance_logs (vehicle_id);

-- transport.trips
ALTER TABLE transport.trips ADD CONSTRAINT fk_trips_transport_permit_id FOREIGN KEY (transport_permit_id) REFERENCES licence.transport_permits (id);
CREATE INDEX ix_trips_transport_permit_id ON transport.trips (transport_permit_id);
ALTER TABLE transport.trips ADD CONSTRAINT fk_trips_vehicle_id FOREIGN KEY (vehicle_id) REFERENCES transport.vehicles (id);
CREATE INDEX ix_trips_vehicle_id ON transport.trips (vehicle_id);
ALTER TABLE transport.trips ADD CONSTRAINT fk_trips_driver_id FOREIGN KEY (driver_id) REFERENCES transport.drivers (id);
CREATE INDEX ix_trips_driver_id ON transport.trips (driver_id);
ALTER TABLE transport.trips ADD CONSTRAINT fk_trips_origin_site_id FOREIGN KEY (origin_site_id) REFERENCES site.sites (id);
CREATE INDEX ix_trips_origin_site_id ON transport.trips (origin_site_id);

-- transport.trip_logs
ALTER TABLE transport.trip_logs ADD CONSTRAINT fk_trip_logs_trip_id FOREIGN KEY (trip_id) REFERENCES transport.trips (id);
CREATE INDEX ix_trip_logs_trip_id ON transport.trip_logs (trip_id);
ALTER TABLE transport.trip_logs ADD CONSTRAINT fk_trip_logs_log_id FOREIGN KEY (log_id) REFERENCES felling.logs (id);
CREATE INDEX ix_trip_logs_log_id ON transport.trip_logs (log_id);

-- transport.trip_checkpoints
ALTER TABLE transport.trip_checkpoints ADD CONSTRAINT fk_trip_checkpoints_trip_id FOREIGN KEY (trip_id) REFERENCES transport.trips (id);
CREATE INDEX ix_trip_checkpoints_trip_id ON transport.trip_checkpoints (trip_id);

-- transport.delivery_notes
ALTER TABLE transport.delivery_notes ADD CONSTRAINT fk_delivery_notes_trip_id FOREIGN KEY (trip_id) REFERENCES transport.trips (id);
CREATE INDEX ix_delivery_notes_trip_id ON transport.delivery_notes (trip_id);
ALTER TABLE transport.delivery_notes ADD CONSTRAINT fk_delivery_notes_file_id FOREIGN KEY (file_id) REFERENCES admin.files (id);
CREATE INDEX ix_delivery_notes_file_id ON transport.delivery_notes (file_id);

-- transport.reconciliations
ALTER TABLE transport.reconciliations ADD CONSTRAINT fk_reconciliations_trip_id FOREIGN KEY (trip_id) REFERENCES transport.trips (id);
CREATE INDEX ix_reconciliations_trip_id ON transport.reconciliations (trip_id);

-- sawmill.log_receipts
ALTER TABLE sawmill.log_receipts ADD CONSTRAINT fk_log_receipts_trip_id FOREIGN KEY (trip_id) REFERENCES transport.trips (id);
CREATE INDEX ix_log_receipts_trip_id ON sawmill.log_receipts (trip_id);
ALTER TABLE sawmill.log_receipts ADD CONSTRAINT fk_log_receipts_yard_location_id FOREIGN KEY (yard_location_id) REFERENCES inventory.locations (id);
CREATE INDEX ix_log_receipts_yard_location_id ON sawmill.log_receipts (yard_location_id);

-- sawmill.log_receipt_lines
ALTER TABLE sawmill.log_receipt_lines ADD CONSTRAINT fk_log_receipt_lines_receipt_id FOREIGN KEY (receipt_id) REFERENCES sawmill.log_receipts (id);
CREATE INDEX ix_log_receipt_lines_receipt_id ON sawmill.log_receipt_lines (receipt_id);

-- sawmill.machine_sessions
ALTER TABLE sawmill.machine_sessions ADD CONSTRAINT fk_machine_sessions_machine_id FOREIGN KEY (machine_id) REFERENCES sawmill.machines (id);
CREATE INDEX ix_machine_sessions_machine_id ON sawmill.machine_sessions (machine_id);
ALTER TABLE sawmill.machine_sessions ADD CONSTRAINT fk_machine_sessions_order_id FOREIGN KEY (order_id) REFERENCES sawmill.processing_orders (id);
CREATE INDEX ix_machine_sessions_order_id ON sawmill.machine_sessions (order_id);

-- sawmill.machine_downtime
ALTER TABLE sawmill.machine_downtime ADD CONSTRAINT fk_machine_downtime_machine_id FOREIGN KEY (machine_id) REFERENCES sawmill.machines (id);
CREATE INDEX ix_machine_downtime_machine_id ON sawmill.machine_downtime (machine_id);

-- sawmill.processing_orders
ALTER TABLE sawmill.processing_orders ADD CONSTRAINT fk_processing_orders_machine_id FOREIGN KEY (machine_id) REFERENCES sawmill.machines (id);
CREATE INDEX ix_processing_orders_machine_id ON sawmill.processing_orders (machine_id);
ALTER TABLE sawmill.processing_orders ADD CONSTRAINT fk_processing_orders_species_id FOREIGN KEY (species_id) REFERENCES admin.species (id);
CREATE INDEX ix_processing_orders_species_id ON sawmill.processing_orders (species_id);
ALTER TABLE sawmill.processing_orders ADD CONSTRAINT fk_processing_orders_sales_order_id FOREIGN KEY (sales_order_id) REFERENCES sales.sales_orders (id);
CREATE INDEX ix_processing_orders_sales_order_id ON sawmill.processing_orders (sales_order_id);

-- sawmill.processing_inputs
ALTER TABLE sawmill.processing_inputs ADD CONSTRAINT fk_processing_inputs_order_id FOREIGN KEY (order_id) REFERENCES sawmill.processing_orders (id);
CREATE INDEX ix_processing_inputs_order_id ON sawmill.processing_inputs (order_id);

-- sawmill.planned_outputs
ALTER TABLE sawmill.planned_outputs ADD CONSTRAINT fk_planned_outputs_order_id FOREIGN KEY (order_id) REFERENCES sawmill.processing_orders (id);
CREATE INDEX ix_planned_outputs_order_id ON sawmill.planned_outputs (order_id);

-- sawmill.production_outputs
ALTER TABLE sawmill.production_outputs ADD CONSTRAINT fk_production_outputs_order_id FOREIGN KEY (order_id) REFERENCES sawmill.processing_orders (id);
CREATE INDEX ix_production_outputs_order_id ON sawmill.production_outputs (order_id);

-- sawmill.production_output_lines
ALTER TABLE sawmill.production_output_lines ADD CONSTRAINT fk_production_output_lines_output_id FOREIGN KEY (output_id) REFERENCES sawmill.production_outputs (id);
CREATE INDEX ix_production_output_lines_output_id ON sawmill.production_output_lines (output_id);
ALTER TABLE sawmill.production_output_lines ADD CONSTRAINT fk_production_output_lines_stock_item_id FOREIGN KEY (stock_item_id) REFERENCES inventory.stock_items (id);
CREATE INDEX ix_production_output_lines_stock_item_id ON sawmill.production_output_lines (stock_item_id);

-- sawmill.production_wastage
ALTER TABLE sawmill.production_wastage ADD CONSTRAINT fk_production_wastage_output_id FOREIGN KEY (output_id) REFERENCES sawmill.production_outputs (id);
CREATE INDEX ix_production_wastage_output_id ON sawmill.production_wastage (output_id);

-- sawmill.quality_inspections
ALTER TABLE sawmill.quality_inspections ADD CONSTRAINT fk_quality_inspections_output_id FOREIGN KEY (output_id) REFERENCES sawmill.production_outputs (id);
CREATE INDEX ix_quality_inspections_output_id ON sawmill.quality_inspections (output_id);

-- sawmill.inspection_evidence
ALTER TABLE sawmill.inspection_evidence ADD CONSTRAINT fk_inspection_evidence_inspection_id FOREIGN KEY (inspection_id) REFERENCES sawmill.quality_inspections (id);
CREATE INDEX ix_inspection_evidence_inspection_id ON sawmill.inspection_evidence (inspection_id);
ALTER TABLE sawmill.inspection_evidence ADD CONSTRAINT fk_inspection_evidence_file_id FOREIGN KEY (file_id) REFERENCES admin.files (id);
CREATE INDEX ix_inspection_evidence_file_id ON sawmill.inspection_evidence (file_id);

-- inventory.locations
ALTER TABLE inventory.locations ADD CONSTRAINT fk_locations_parent_id FOREIGN KEY (parent_id) REFERENCES inventory.locations (id);
CREATE INDEX ix_locations_parent_id ON inventory.locations (parent_id);

-- inventory.stock_take_sessions
ALTER TABLE inventory.stock_take_sessions ADD CONSTRAINT fk_stock_take_sessions_location_id FOREIGN KEY (location_id) REFERENCES inventory.locations (id);
CREATE INDEX ix_stock_take_sessions_location_id ON inventory.stock_take_sessions (location_id);

-- inventory.stock_take_counts
ALTER TABLE inventory.stock_take_counts ADD CONSTRAINT fk_stock_take_counts_session_id FOREIGN KEY (session_id) REFERENCES inventory.stock_take_sessions (id);
CREATE INDEX ix_stock_take_counts_session_id ON inventory.stock_take_counts (session_id);
ALTER TABLE inventory.stock_take_counts ADD CONSTRAINT fk_stock_take_counts_item_id FOREIGN KEY (item_id) REFERENCES inventory.stock_items (id);
CREATE INDEX ix_stock_take_counts_item_id ON inventory.stock_take_counts (item_id);

-- inventory.stock_items
ALTER TABLE inventory.stock_items ADD CONSTRAINT fk_stock_items_species_id FOREIGN KEY (species_id) REFERENCES admin.species (id);
CREATE INDEX ix_stock_items_species_id ON inventory.stock_items (species_id);
ALTER TABLE inventory.stock_items ADD CONSTRAINT fk_stock_items_location_id FOREIGN KEY (location_id) REFERENCES inventory.locations (id);
CREATE INDEX ix_stock_items_location_id ON inventory.stock_items (location_id);
ALTER TABLE inventory.stock_items ADD CONSTRAINT fk_stock_items_log_id FOREIGN KEY (log_id) REFERENCES felling.logs (id);
CREATE INDEX ix_stock_items_log_id ON inventory.stock_items (log_id);

-- inventory.stock_valuation_snapshots
ALTER TABLE inventory.stock_valuation_snapshots ADD CONSTRAINT fk_stock_valuation_snapshots_item_id FOREIGN KEY (item_id) REFERENCES inventory.stock_items (id);
CREATE INDEX ix_stock_valuation_snapshots_item_id ON inventory.stock_valuation_snapshots (item_id);

-- inventory.stock_movements
ALTER TABLE inventory.stock_movements ADD CONSTRAINT fk_stock_movements_item_id FOREIGN KEY (item_id) REFERENCES inventory.stock_items (id);
CREATE INDEX ix_stock_movements_item_id ON inventory.stock_movements (item_id);
ALTER TABLE inventory.stock_movements ADD CONSTRAINT fk_stock_movements_from_location_id FOREIGN KEY (from_location_id) REFERENCES inventory.locations (id);
CREATE INDEX ix_stock_movements_from_location_id ON inventory.stock_movements (from_location_id);
ALTER TABLE inventory.stock_movements ADD CONSTRAINT fk_stock_movements_to_location_id FOREIGN KEY (to_location_id) REFERENCES inventory.locations (id);
CREATE INDEX ix_stock_movements_to_location_id ON inventory.stock_movements (to_location_id);

-- inventory.stock_reservations
ALTER TABLE inventory.stock_reservations ADD CONSTRAINT fk_stock_reservations_item_id FOREIGN KEY (item_id) REFERENCES inventory.stock_items (id);
CREATE INDEX ix_stock_reservations_item_id ON inventory.stock_reservations (item_id);

-- inventory.stock_adjustments
ALTER TABLE inventory.stock_adjustments ADD CONSTRAINT fk_stock_adjustments_item_id FOREIGN KEY (item_id) REFERENCES inventory.stock_items (id);
CREATE INDEX ix_stock_adjustments_item_id ON inventory.stock_adjustments (item_id);
ALTER TABLE inventory.stock_adjustments ADD CONSTRAINT fk_stock_adjustments_movement_id FOREIGN KEY (movement_id) REFERENCES inventory.stock_movements (id);
CREATE INDEX ix_stock_adjustments_movement_id ON inventory.stock_adjustments (movement_id);

-- sales.price_lists
ALTER TABLE sales.price_lists ADD CONSTRAINT fk_price_lists_species_id FOREIGN KEY (species_id) REFERENCES admin.species (id);
CREATE INDEX ix_price_lists_species_id ON sales.price_lists (species_id);

-- sales.quotations
ALTER TABLE sales.quotations ADD CONSTRAINT fk_quotations_customer_id FOREIGN KEY (customer_id) REFERENCES sales.customers (id);
CREATE INDEX ix_quotations_customer_id ON sales.quotations (customer_id);

-- sales.quotation_lines
ALTER TABLE sales.quotation_lines ADD CONSTRAINT fk_quotation_lines_quotation_id FOREIGN KEY (quotation_id) REFERENCES sales.quotations (id);
CREATE INDEX ix_quotation_lines_quotation_id ON sales.quotation_lines (quotation_id);
ALTER TABLE sales.quotation_lines ADD CONSTRAINT fk_quotation_lines_price_list_id FOREIGN KEY (price_list_id) REFERENCES sales.price_lists (id);
CREATE INDEX ix_quotation_lines_price_list_id ON sales.quotation_lines (price_list_id);
ALTER TABLE sales.quotation_lines ADD CONSTRAINT fk_quotation_lines_species_id FOREIGN KEY (species_id) REFERENCES admin.species (id);
CREATE INDEX ix_quotation_lines_species_id ON sales.quotation_lines (species_id);

-- sales.sales_orders
ALTER TABLE sales.sales_orders ADD CONSTRAINT fk_sales_orders_customer_id FOREIGN KEY (customer_id) REFERENCES sales.customers (id);
CREATE INDEX ix_sales_orders_customer_id ON sales.sales_orders (customer_id);
ALTER TABLE sales.sales_orders ADD CONSTRAINT fk_sales_orders_quotation_id FOREIGN KEY (quotation_id) REFERENCES sales.quotations (id);
CREATE INDEX ix_sales_orders_quotation_id ON sales.sales_orders (quotation_id);

-- sales.sales_order_lines
ALTER TABLE sales.sales_order_lines ADD CONSTRAINT fk_sales_order_lines_order_id FOREIGN KEY (order_id) REFERENCES sales.sales_orders (id);
CREATE INDEX ix_sales_order_lines_order_id ON sales.sales_order_lines (order_id);
ALTER TABLE sales.sales_order_lines ADD CONSTRAINT fk_sales_order_lines_species_id FOREIGN KEY (species_id) REFERENCES admin.species (id);
CREATE INDEX ix_sales_order_lines_species_id ON sales.sales_order_lines (species_id);
ALTER TABLE sales.sales_order_lines ADD CONSTRAINT fk_sales_order_lines_reservation_id FOREIGN KEY (reservation_id) REFERENCES inventory.stock_reservations (id);
CREATE INDEX ix_sales_order_lines_reservation_id ON sales.sales_order_lines (reservation_id);

-- sales.credit_events
ALTER TABLE sales.credit_events ADD CONSTRAINT fk_credit_events_customer_id FOREIGN KEY (customer_id) REFERENCES sales.customers (id);
CREATE INDEX ix_credit_events_customer_id ON sales.credit_events (customer_id);

-- sales.credit_overrides
ALTER TABLE sales.credit_overrides ADD CONSTRAINT fk_credit_overrides_customer_id FOREIGN KEY (customer_id) REFERENCES sales.customers (id);
CREATE INDEX ix_credit_overrides_customer_id ON sales.credit_overrides (customer_id);
ALTER TABLE sales.credit_overrides ADD CONSTRAINT fk_credit_overrides_order_id FOREIGN KEY (order_id) REFERENCES sales.sales_orders (id);
CREATE INDEX ix_credit_overrides_order_id ON sales.credit_overrides (order_id);

-- sales.dispatches
ALTER TABLE sales.dispatches ADD CONSTRAINT fk_dispatches_order_id FOREIGN KEY (order_id) REFERENCES sales.sales_orders (id);
CREATE INDEX ix_dispatches_order_id ON sales.dispatches (order_id);
ALTER TABLE sales.dispatches ADD CONSTRAINT fk_dispatches_vehicle_id FOREIGN KEY (vehicle_id) REFERENCES transport.vehicles (id);
CREATE INDEX ix_dispatches_vehicle_id ON sales.dispatches (vehicle_id);

-- sales.dispatch_lines
ALTER TABLE sales.dispatch_lines ADD CONSTRAINT fk_dispatch_lines_dispatch_id FOREIGN KEY (dispatch_id) REFERENCES sales.dispatches (id);
CREATE INDEX ix_dispatch_lines_dispatch_id ON sales.dispatch_lines (dispatch_id);
ALTER TABLE sales.dispatch_lines ADD CONSTRAINT fk_dispatch_lines_order_line_id FOREIGN KEY (order_line_id) REFERENCES sales.sales_order_lines (id);
CREATE INDEX ix_dispatch_lines_order_line_id ON sales.dispatch_lines (order_line_id);
ALTER TABLE sales.dispatch_lines ADD CONSTRAINT fk_dispatch_lines_stock_item_id FOREIGN KEY (stock_item_id) REFERENCES inventory.stock_items (id);
CREATE INDEX ix_dispatch_lines_stock_item_id ON sales.dispatch_lines (stock_item_id);
ALTER TABLE sales.dispatch_lines ADD CONSTRAINT fk_dispatch_lines_movement_id FOREIGN KEY (movement_id) REFERENCES inventory.stock_movements (id);
CREATE INDEX ix_dispatch_lines_movement_id ON sales.dispatch_lines (movement_id);

-- sales.payments
ALTER TABLE sales.payments ADD CONSTRAINT fk_payments_customer_id FOREIGN KEY (customer_id) REFERENCES sales.customers (id);
CREATE INDEX ix_payments_customer_id ON sales.payments (customer_id);

-- sales.payment_allocations
ALTER TABLE sales.payment_allocations ADD CONSTRAINT fk_payment_allocations_payment_id FOREIGN KEY (payment_id) REFERENCES sales.payments (id);
CREATE INDEX ix_payment_allocations_payment_id ON sales.payment_allocations (payment_id);
ALTER TABLE sales.payment_allocations ADD CONSTRAINT fk_payment_allocations_invoice_id FOREIGN KEY (invoice_id) REFERENCES sales.invoices (id);
CREATE INDEX ix_payment_allocations_invoice_id ON sales.payment_allocations (invoice_id);

-- sales.credit_notes
ALTER TABLE sales.credit_notes ADD CONSTRAINT fk_credit_notes_invoice_id FOREIGN KEY (invoice_id) REFERENCES sales.invoices (id);
CREATE INDEX ix_credit_notes_invoice_id ON sales.credit_notes (invoice_id);
ALTER TABLE sales.credit_notes ADD CONSTRAINT fk_credit_notes_case_id FOREIGN KEY (case_id) REFERENCES sales.cases (id);
CREATE INDEX ix_credit_notes_case_id ON sales.credit_notes (case_id);

-- sales.export_sales
ALTER TABLE sales.export_sales ADD CONSTRAINT fk_export_sales_order_id FOREIGN KEY (order_id) REFERENCES sales.sales_orders (id);
CREATE INDEX ix_export_sales_order_id ON sales.export_sales (order_id);
ALTER TABLE sales.export_sales ADD CONSTRAINT fk_export_sales_customer_id FOREIGN KEY (customer_id) REFERENCES sales.customers (id);
CREATE INDEX ix_export_sales_customer_id ON sales.export_sales (customer_id);

-- sales.export_documents
ALTER TABLE sales.export_documents ADD CONSTRAINT fk_export_documents_export_sale_id FOREIGN KEY (export_sale_id) REFERENCES sales.export_sales (id);
CREATE INDEX ix_export_documents_export_sale_id ON sales.export_documents (export_sale_id);
ALTER TABLE sales.export_documents ADD CONSTRAINT fk_export_documents_file_id FOREIGN KEY (file_id) REFERENCES admin.files (id);
CREATE INDEX ix_export_documents_file_id ON sales.export_documents (file_id);

-- sales.invoices
ALTER TABLE sales.invoices ADD CONSTRAINT fk_invoices_customer_id FOREIGN KEY (customer_id) REFERENCES sales.customers (id);
CREATE INDEX ix_invoices_customer_id ON sales.invoices (customer_id);
ALTER TABLE sales.invoices ADD CONSTRAINT fk_invoices_order_id FOREIGN KEY (order_id) REFERENCES sales.sales_orders (id);
CREATE INDEX ix_invoices_order_id ON sales.invoices (order_id);
ALTER TABLE sales.invoices ADD CONSTRAINT fk_invoices_dispatch_id FOREIGN KEY (dispatch_id) REFERENCES sales.dispatches (id);
CREATE INDEX ix_invoices_dispatch_id ON sales.invoices (dispatch_id);

-- sales.invoice_lines
ALTER TABLE sales.invoice_lines ADD CONSTRAINT fk_invoice_lines_invoice_id FOREIGN KEY (invoice_id) REFERENCES sales.invoices (id);
CREATE INDEX ix_invoice_lines_invoice_id ON sales.invoice_lines (invoice_id);
ALTER TABLE sales.invoice_lines ADD CONSTRAINT fk_invoice_lines_species_id FOREIGN KEY (species_id) REFERENCES admin.species (id);
CREATE INDEX ix_invoice_lines_species_id ON sales.invoice_lines (species_id);

-- sales.cases
ALTER TABLE sales.cases ADD CONSTRAINT fk_cases_customer_id FOREIGN KEY (customer_id) REFERENCES sales.customers (id);
CREATE INDEX ix_cases_customer_id ON sales.cases (customer_id);
ALTER TABLE sales.cases ADD CONSTRAINT fk_cases_invoice_id FOREIGN KEY (invoice_id) REFERENCES sales.invoices (id);
CREATE INDEX ix_cases_invoice_id ON sales.cases (invoice_id);
ALTER TABLE sales.cases ADD CONSTRAINT fk_cases_order_id FOREIGN KEY (order_id) REFERENCES sales.sales_orders (id);
CREATE INDEX ix_cases_order_id ON sales.cases (order_id);

-- sales.case_items
ALTER TABLE sales.case_items ADD CONSTRAINT fk_case_items_case_id FOREIGN KEY (case_id) REFERENCES sales.cases (id);
CREATE INDEX ix_case_items_case_id ON sales.case_items (case_id);
ALTER TABLE sales.case_items ADD CONSTRAINT fk_case_items_invoice_line_id FOREIGN KEY (invoice_line_id) REFERENCES sales.invoice_lines (id);
CREATE INDEX ix_case_items_invoice_line_id ON sales.case_items (invoice_line_id);
ALTER TABLE sales.case_items ADD CONSTRAINT fk_case_items_stock_item_id FOREIGN KEY (stock_item_id) REFERENCES inventory.stock_items (id);
CREATE INDEX ix_case_items_stock_item_id ON sales.case_items (stock_item_id);

-- sales.case_inspections
ALTER TABLE sales.case_inspections ADD CONSTRAINT fk_case_inspections_case_id FOREIGN KEY (case_id) REFERENCES sales.cases (id);
CREATE INDEX ix_case_inspections_case_id ON sales.case_inspections (case_id);

-- sales.case_resolutions
ALTER TABLE sales.case_resolutions ADD CONSTRAINT fk_case_resolutions_case_id FOREIGN KEY (case_id) REFERENCES sales.cases (id);
CREATE INDEX ix_case_resolutions_case_id ON sales.case_resolutions (case_id);

-- sales.case_messages
ALTER TABLE sales.case_messages ADD CONSTRAINT fk_case_messages_case_id FOREIGN KEY (case_id) REFERENCES sales.cases (id);
CREATE INDEX ix_case_messages_case_id ON sales.case_messages (case_id);

-- procurement.purchase_orders
ALTER TABLE procurement.purchase_orders ADD CONSTRAINT fk_purchase_orders_supplier_id FOREIGN KEY (supplier_id) REFERENCES procurement.suppliers (id);
CREATE INDEX ix_purchase_orders_supplier_id ON procurement.purchase_orders (supplier_id);

-- procurement.purchase_order_lines
ALTER TABLE procurement.purchase_order_lines ADD CONSTRAINT fk_purchase_order_lines_po_id FOREIGN KEY (po_id) REFERENCES procurement.purchase_orders (id);
CREATE INDEX ix_purchase_order_lines_po_id ON procurement.purchase_order_lines (po_id);
ALTER TABLE procurement.purchase_order_lines ADD CONSTRAINT fk_purchase_order_lines_stock_item_id FOREIGN KEY (stock_item_id) REFERENCES inventory.stock_items (id);
CREATE INDEX ix_purchase_order_lines_stock_item_id ON procurement.purchase_order_lines (stock_item_id);

-- procurement.goods_received
ALTER TABLE procurement.goods_received ADD CONSTRAINT fk_goods_received_po_id FOREIGN KEY (po_id) REFERENCES procurement.purchase_orders (id);
CREATE INDEX ix_goods_received_po_id ON procurement.goods_received (po_id);
ALTER TABLE procurement.goods_received ADD CONSTRAINT fk_goods_received_supplier_id FOREIGN KEY (supplier_id) REFERENCES procurement.suppliers (id);
CREATE INDEX ix_goods_received_supplier_id ON procurement.goods_received (supplier_id);

-- procurement.goods_received_lines
ALTER TABLE procurement.goods_received_lines ADD CONSTRAINT fk_goods_received_lines_grn_id FOREIGN KEY (grn_id) REFERENCES procurement.goods_received (id);
CREATE INDEX ix_goods_received_lines_grn_id ON procurement.goods_received_lines (grn_id);
ALTER TABLE procurement.goods_received_lines ADD CONSTRAINT fk_goods_received_lines_po_line_id FOREIGN KEY (po_line_id) REFERENCES procurement.purchase_order_lines (id);
CREATE INDEX ix_goods_received_lines_po_line_id ON procurement.goods_received_lines (po_line_id);
ALTER TABLE procurement.goods_received_lines ADD CONSTRAINT fk_goods_received_lines_location_id FOREIGN KEY (location_id) REFERENCES inventory.locations (id);
CREATE INDEX ix_goods_received_lines_location_id ON procurement.goods_received_lines (location_id);
ALTER TABLE procurement.goods_received_lines ADD CONSTRAINT fk_goods_received_lines_movement_id FOREIGN KEY (movement_id) REFERENCES inventory.stock_movements (id);
CREATE INDEX ix_goods_received_lines_movement_id ON procurement.goods_received_lines (movement_id);

-- finance.workers
ALTER TABLE finance.workers ADD CONSTRAINT fk_workers_team_id FOREIGN KEY (team_id) REFERENCES felling.teams (id);
CREATE INDEX ix_workers_team_id ON finance.workers (team_id);

-- finance.wage_records
ALTER TABLE finance.wage_records ADD CONSTRAINT fk_wage_records_worker_id FOREIGN KEY (worker_id) REFERENCES finance.workers (id);
CREATE INDEX ix_wage_records_worker_id ON finance.wage_records (worker_id);

-- finance.wage_adjustments
ALTER TABLE finance.wage_adjustments ADD CONSTRAINT fk_wage_adjustments_wage_record_id FOREIGN KEY (wage_record_id) REFERENCES finance.wage_records (id);
CREATE INDEX ix_wage_adjustments_wage_record_id ON finance.wage_adjustments (wage_record_id);

-- finance.cost_entries
ALTER TABLE finance.cost_entries ADD CONSTRAINT fk_cost_entries_processing_order_id FOREIGN KEY (processing_order_id) REFERENCES sawmill.processing_orders (id);
CREATE INDEX ix_cost_entries_processing_order_id ON finance.cost_entries (processing_order_id);

-- finance.account_mappings
ALTER TABLE finance.account_mappings ADD CONSTRAINT fk_account_mappings_config_id FOREIGN KEY (config_id) REFERENCES finance.accounting_config (id);
CREATE INDEX ix_account_mappings_config_id ON finance.account_mappings (config_id);

-- finance.export_runs
ALTER TABLE finance.export_runs ADD CONSTRAINT fk_export_runs_config_id FOREIGN KEY (config_id) REFERENCES finance.accounting_config (id);
CREATE INDEX ix_export_runs_config_id ON finance.export_runs (config_id);
ALTER TABLE finance.export_runs ADD CONSTRAINT fk_export_runs_file_id FOREIGN KEY (file_id) REFERENCES admin.files (id);
CREATE INDEX ix_export_runs_file_id ON finance.export_runs (file_id);
ALTER TABLE finance.export_runs ADD CONSTRAINT fk_export_runs_rerun_of FOREIGN KEY (rerun_of) REFERENCES finance.export_runs (id);
CREATE INDEX ix_export_runs_rerun_of ON finance.export_runs (rerun_of);

-- reporting.report_schedules
ALTER TABLE reporting.report_schedules ADD CONSTRAINT fk_report_schedules_owner_id FOREIGN KEY (owner_id) REFERENCES auth.users (id);
CREATE INDEX ix_report_schedules_owner_id ON reporting.report_schedules (owner_id);

-- reporting.report_runs
ALTER TABLE reporting.report_runs ADD CONSTRAINT fk_report_runs_schedule_id FOREIGN KEY (schedule_id) REFERENCES reporting.report_schedules (id);
CREATE INDEX ix_report_runs_schedule_id ON reporting.report_runs (schedule_id);
ALTER TABLE reporting.report_runs ADD CONSTRAINT fk_report_runs_file_id FOREIGN KEY (file_id) REFERENCES admin.files (id);
CREATE INDEX ix_report_runs_file_id ON reporting.report_runs (file_id);

-- reporting.shared_links
ALTER TABLE reporting.shared_links ADD CONSTRAINT fk_shared_links_run_id FOREIGN KEY (run_id) REFERENCES reporting.report_runs (id);
CREATE INDEX ix_shared_links_run_id ON reporting.shared_links (run_id);

-- auth.user_roles (written by hand in the auth migration)
CREATE INDEX ix_user_roles_role_id ON auth.user_roles (role_id);
