-- Starting reference data. FR-01 / FR-02 own the role matrix; FR-57 owns species and volume settings.
-- The first admin USER is not created here (no passwords in migrations). In the dev profile DevDataSeeder creates it.

INSERT INTO auth.roles (code, name, description, is_system, active) VALUES
    ('ADMIN', 'Administrator', 'Full access to every area', true, true),
    ('MANAGER', 'Operations manager', 'Reads everything, approves in every area', true, true),
    ('FOREST_OFFICER', 'Forest officer', 'Licences, permits, sites, trees and felling', false, true),
    ('TRANSPORT_OFFICER', 'Transport officer', 'Trips, delivery notes, vehicles and drivers', false, true),
    ('SAWMILL_SUPERVISOR', 'Sawmill supervisor', 'Log receiving, processing, output and grading', false, true),
    ('STOREKEEPER', 'Storekeeper', 'Stock, movements, stock take and goods received', false, true),
    ('SALES_OFFICER', 'Sales officer', 'Customers, quotations, orders and dispatch', false, true),
    ('ACCOUNTANT', 'Accountant', 'Invoices, payments, credit control, wages and costing', false, true),
    ('AUDITOR', 'Auditor', 'Read-only access to every area and the audit log', true, true),
    ('CUSTOMER', 'Customer (portal)', 'Customer portal only (FR-42)', true, true);

INSERT INTO auth.role_permissions (role_id, area, can_create, can_read, can_update, can_approve) VALUES
    ((SELECT id FROM auth.roles WHERE code = 'ADMIN'), 'LICENCES_PERMITS', true, true, true, true),
    ((SELECT id FROM auth.roles WHERE code = 'ADMIN'), 'TREES_FELLING', true, true, true, true),
    ((SELECT id FROM auth.roles WHERE code = 'ADMIN'), 'TRANSPORT', true, true, true, true),
    ((SELECT id FROM auth.roles WHERE code = 'ADMIN'), 'PRODUCTION', true, true, true, true),
    ((SELECT id FROM auth.roles WHERE code = 'ADMIN'), 'INVENTORY', true, true, true, true),
    ((SELECT id FROM auth.roles WHERE code = 'ADMIN'), 'CUSTOMERS_SALES', true, true, true, true),
    ((SELECT id FROM auth.roles WHERE code = 'ADMIN'), 'INVOICES_PAYMENTS', true, true, true, true),
    ((SELECT id FROM auth.roles WHERE code = 'ADMIN'), 'PROCUREMENT', true, true, true, true),
    ((SELECT id FROM auth.roles WHERE code = 'ADMIN'), 'REPORTS', true, true, true, true),
    ((SELECT id FROM auth.roles WHERE code = 'ADMIN'), 'USERS_SETTINGS', true, true, true, true),
    ((SELECT id FROM auth.roles WHERE code = 'MANAGER'), 'LICENCES_PERMITS', true, true, true, true),
    ((SELECT id FROM auth.roles WHERE code = 'MANAGER'), 'TREES_FELLING', true, true, true, true),
    ((SELECT id FROM auth.roles WHERE code = 'MANAGER'), 'TRANSPORT', true, true, true, true),
    ((SELECT id FROM auth.roles WHERE code = 'MANAGER'), 'PRODUCTION', true, true, true, true),
    ((SELECT id FROM auth.roles WHERE code = 'MANAGER'), 'INVENTORY', true, true, true, true),
    ((SELECT id FROM auth.roles WHERE code = 'MANAGER'), 'CUSTOMERS_SALES', true, true, true, true),
    ((SELECT id FROM auth.roles WHERE code = 'MANAGER'), 'INVOICES_PAYMENTS', true, true, true, true),
    ((SELECT id FROM auth.roles WHERE code = 'MANAGER'), 'PROCUREMENT', true, true, true, true),
    ((SELECT id FROM auth.roles WHERE code = 'MANAGER'), 'REPORTS', true, true, true, true),
    ((SELECT id FROM auth.roles WHERE code = 'MANAGER'), 'USERS_SETTINGS', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'FOREST_OFFICER'), 'LICENCES_PERMITS', true, true, true, false),
    ((SELECT id FROM auth.roles WHERE code = 'FOREST_OFFICER'), 'TREES_FELLING', true, true, true, false),
    ((SELECT id FROM auth.roles WHERE code = 'FOREST_OFFICER'), 'TRANSPORT', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'FOREST_OFFICER'), 'REPORTS', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'TRANSPORT_OFFICER'), 'TRANSPORT', true, true, true, false),
    ((SELECT id FROM auth.roles WHERE code = 'TRANSPORT_OFFICER'), 'LICENCES_PERMITS', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'TRANSPORT_OFFICER'), 'TREES_FELLING', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'TRANSPORT_OFFICER'), 'REPORTS', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'SAWMILL_SUPERVISOR'), 'PRODUCTION', true, true, true, true),
    ((SELECT id FROM auth.roles WHERE code = 'SAWMILL_SUPERVISOR'), 'INVENTORY', true, true, true, false),
    ((SELECT id FROM auth.roles WHERE code = 'SAWMILL_SUPERVISOR'), 'TRANSPORT', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'SAWMILL_SUPERVISOR'), 'REPORTS', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'STOREKEEPER'), 'INVENTORY', true, true, true, false),
    ((SELECT id FROM auth.roles WHERE code = 'STOREKEEPER'), 'PROCUREMENT', true, true, true, false),
    ((SELECT id FROM auth.roles WHERE code = 'STOREKEEPER'), 'PRODUCTION', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'STOREKEEPER'), 'REPORTS', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'SALES_OFFICER'), 'CUSTOMERS_SALES', true, true, true, false),
    ((SELECT id FROM auth.roles WHERE code = 'SALES_OFFICER'), 'INVENTORY', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'SALES_OFFICER'), 'INVOICES_PAYMENTS', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'SALES_OFFICER'), 'REPORTS', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'ACCOUNTANT'), 'INVOICES_PAYMENTS', true, true, true, true),
    ((SELECT id FROM auth.roles WHERE code = 'ACCOUNTANT'), 'CUSTOMERS_SALES', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'ACCOUNTANT'), 'PROCUREMENT', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'ACCOUNTANT'), 'REPORTS', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'AUDITOR'), 'LICENCES_PERMITS', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'AUDITOR'), 'TREES_FELLING', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'AUDITOR'), 'TRANSPORT', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'AUDITOR'), 'PRODUCTION', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'AUDITOR'), 'INVENTORY', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'AUDITOR'), 'CUSTOMERS_SALES', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'AUDITOR'), 'INVOICES_PAYMENTS', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'AUDITOR'), 'PROCUREMENT', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'AUDITOR'), 'REPORTS', false, true, false, false),
    ((SELECT id FROM auth.roles WHERE code = 'AUDITOR'), 'USERS_SETTINGS', false, true, false, false);

INSERT INTO admin.species (code, common_name, scientific_name, local_name, density_kg_m3, active) VALUES
    ('TEAK', 'Teak', 'Tectona grandis', 'Thekka', 650.00, true),
    ('MAHOGANY', 'Mahogany', 'Swietenia macrophylla', 'Mahogani', 560.00, true),
    ('EUCALYPTUS', 'Eucalyptus', 'Eucalyptus grandis', 'Eucalyptus', 590.00, true),
    ('PINE', 'Caribbean pine', 'Pinus caribaea', 'Pinus', 510.00, true),
    ('JAK', 'Jak', 'Artocarpus heterophyllus', 'Kos', 600.00, true),
    ('RUBBER', 'Rubber', 'Hevea brasiliensis', 'Rubber', 560.00, true);

-- BR-13: one approved volume method from the start (Smalian, 3 decimal places).
INSERT INTO admin.volume_settings (formula, bark_allowance_pct, rounding_scale, effective_from, status)
VALUES ('SMALIAN', 0.00, 3, DATE '2026-01-01', 'APPROVED');

INSERT INTO inventory.locations (code, name, type, active) VALUES
    ('YARD-01', 'Log yard', 'YARD', true),
    ('MILL-01', 'Sawmill floor', 'MILL', true),
    ('WH-01', 'Finished goods warehouse', 'WAREHOUSE', true);

INSERT INTO admin.backup_schedule (cron, keep_daily, keep_weekly, keep_monthly, active)
VALUES ('0 0 2 * * *', 7, 4, 12, true);

INSERT INTO finance.margin_settings (target_margin_pct, warning_margin_pct, effective_from)
VALUES (20.00, 10.00, DATE '2026-01-01');

INSERT INTO finance.accounting_config (target_format, period_close_day, active) VALUES ('CSV', 5, true);

INSERT INTO admin.system_settings (section, "values") VALUES
    ('company', '{"name": "TimberTrack", "timezone": "Asia/Colombo", "currency": "LKR", "locale": "en-LK"}'),
    ('security', '{"sessionTimeoutMinutes": 30, "passwordMinLength": 12, "lockoutAttempts": 5, "lockoutMinutes": 15, "mfaRequiredForAdmins": true}'),
    ('notifications', '{"expiryAlertDays": [30, 14, 7, 0], "emailEnabled": false}'),
    ('transport', '{"tolerancePct": 2.0}'),
    ('entry', '{"deadlineDays": 3}'),
    ('files', '{"maxUploadMb": 5, "allowedTypes": ["application/pdf", "image/png", "image/jpeg", "image/webp"]}');
