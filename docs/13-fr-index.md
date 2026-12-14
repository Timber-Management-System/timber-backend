# FR index

Every FR, its package and how much is left. "CRUD" = list/get/create/update endpoints that already work;
"actions" = status actions (work, business checks TODO); "501" = endpoints that answer 501 until built.

| FR | Title | Package | Resources | Actions | 501 endpoints | Rules | Owner |
| --- | --- | --- | --- | --- | --- | --- | --- |
| FR-01 | Authentication and roles | [`useraccess/fr01_authentication`](../src/main/java/lk/timbertrack/useraccess/fr01_authentication/README.md) | 0 | 0 | 4 |  | Lead A - @chathuka55 |
| FR-02 | User management | [`useraccess/fr02_user_management`](../src/main/java/lk/timbertrack/useraccess/fr02_user_management/README.md) | 2 | 3 | 0 | BR-07, BR-09 | D01 |
| FR-03 | Audit log | [`admin/fr03_audit_log`](../src/main/java/lk/timbertrack/admin/fr03_audit_log/README.md) | 1 | 0 | 1 | BR-09 | D02 |
| FR-56 | Notifications | [`admin/fr56_notifications`](../src/main/java/lk/timbertrack/admin/fr56_notifications/README.md) | 3 | 0 | 3 |  | D01 |
| FR-57 | Master data | [`admin/fr57_master_data`](../src/main/java/lk/timbertrack/admin/fr57_master_data/README.md) | 2 | 2 | 0 | BR-07, BR-13, BR-15 | D02 |
| FR-58 | Backup and system configuration | [`admin/fr58_backup_config`](../src/main/java/lk/timbertrack/admin/fr58_backup_config/README.md) | 2 | 0 | 2 |  | D02 |
| FR-04 | Company licence | [`licence/fr04_company_licence`](../src/main/java/lk/timbertrack/licence/fr04_company_licence/README.md) | 1 | 2 | 0 | BR-06 | D03 |
| FR-05 | Felling permit | [`licence/fr05_felling_permit`](../src/main/java/lk/timbertrack/licence/fr05_felling_permit/README.md) | 1 | 5 | 0 | BR-01, BR-06, BR-07 | D03 |
| FR-06 | Quota tracking | [`licence/fr06_quota_tracking`](../src/main/java/lk/timbertrack/licence/fr06_quota_tracking/README.md) | 2 | 0 | 1 | BR-01, BR-02 | D04 |
| FR-07 | Expiry alerts | [`licence/fr07_expiry_alerts`](../src/main/java/lk/timbertrack/licence/fr07_expiry_alerts/README.md) | 1 | 0 | 1 | BR-06 | D04 |
| FR-08 | Transport permit | [`licence/fr08_transport_permit`](../src/main/java/lk/timbertrack/licence/fr08_transport_permit/README.md) | 1 | 4 | 0 | BR-04, BR-06, BR-07 | D05 |
| FR-09 | Permit documents | [`licence/fr09_permit_documents`](../src/main/java/lk/timbertrack/licence/fr09_permit_documents/README.md) | 1 | 0 | 1 |  | D05 |
| FR-10 | Site and lot | [`site/fr10_site_lot`](../src/main/java/lk/timbertrack/site/fr10_site_lot/README.md) | 1 | 1 | 0 |  | D06 |
| FR-11 | Tree survey | [`site/fr11_tree_survey`](../src/main/java/lk/timbertrack/site/fr11_tree_survey/README.md) | 1 | 0 | 1 | BR-02, BR-13 | D06 |
| FR-12 | Tree approval | [`site/fr12_tree_approval`](../src/main/java/lk/timbertrack/site/fr12_tree_approval/README.md) | 1 | 0 | 3 | BR-02, BR-07 | D07 |
| FR-13 | Protected species | [`site/fr13_protected_species`](../src/main/java/lk/timbertrack/site/fr13_protected_species/README.md) | 1 | 0 | 0 | BR-02 | D07 |
| FR-14 | Replanting | [`site/fr14_replanting`](../src/main/java/lk/timbertrack/site/fr14_replanting/README.md) | 1 | 0 | 0 |  | D06 |
| FR-15 | Work orders | [`felling/fr15_work_orders`](../src/main/java/lk/timbertrack/felling/fr15_work_orders/README.md) | 2 | 3 | 1 | BR-02, BR-06 | D08 |
| FR-16 | Felled trees | [`felling/fr16_felled_trees`](../src/main/java/lk/timbertrack/felling/fr16_felled_trees/README.md) | 1 | 0 | 0 | BR-01, BR-03, BR-10 | D08 |
| FR-17 | Log tags | [`felling/fr17_log_tags`](../src/main/java/lk/timbertrack/felling/fr17_log_tags/README.md) | 1 | 1 | 1 | BR-03, BR-13, BR-15 | D09 |
| FR-18 | Equipment, labour and safety | [`felling/fr18_equipment_safety`](../src/main/java/lk/timbertrack/felling/fr18_equipment_safety/README.md) | 3 | 4 | 0 | BR-10 | D09 |
| FR-19 | Offline field capture (WR-05) | [`felling/fr19_offline_capture`](../src/main/java/lk/timbertrack/felling/fr19_offline_capture/README.md) | 1 | 0 | 2 | BR-01, BR-03, BR-10 | D10 |
| FR-20 | Trips | [`transport/fr20_trips`](../src/main/java/lk/timbertrack/transport/fr20_trips/README.md) | 1 | 3 | 0 | BR-04, BR-11 | D11 |
| FR-21 | Delivery notes | [`transport/fr21_delivery_notes`](../src/main/java/lk/timbertrack/transport/fr21_delivery_notes/README.md) | 1 | 0 | 1 | BR-11 | D11 |
| FR-22 | Trip reconciliation | [`transport/fr22_reconciliation`](../src/main/java/lk/timbertrack/transport/fr22_reconciliation/README.md) | 1 | 1 | 0 | BR-07, BR-11 | D12 |
| FR-23 | Vehicles and drivers | [`transport/fr23_vehicles_drivers`](../src/main/java/lk/timbertrack/transport/fr23_vehicles_drivers/README.md) | 4 | 0 | 0 |  | D12 |
| FR-24 | Log receiving | [`sawmill/fr24_log_receiving`](../src/main/java/lk/timbertrack/sawmill/fr24_log_receiving/README.md) | 1 | 1 | 0 | BR-03, BR-13 | D13 |
| FR-25 | Processing orders | [`sawmill/fr25_processing_orders`](../src/main/java/lk/timbertrack/sawmill/fr25_processing_orders/README.md) | 1 | 4 | 0 | BR-05 | D13 |
| FR-26 | Production output | [`sawmill/fr26_production_output`](../src/main/java/lk/timbertrack/sawmill/fr26_production_output/README.md) | 1 | 2 | 0 | BR-14 | D14 |
| FR-27 | Machine usage | [`sawmill/fr27_machine_usage`](../src/main/java/lk/timbertrack/sawmill/fr27_machine_usage/README.md) | 3 | 0 | 1 |  | D14 |
| FR-28 | Quality grading | [`sawmill/fr28_quality_grading`](../src/main/java/lk/timbertrack/sawmill/fr28_quality_grading/README.md) | 1 | 0 | 0 |  | D14 |
| FR-29 | Stock overview | [`inventory/fr29_stock_overview`](../src/main/java/lk/timbertrack/inventory/fr29_stock_overview/README.md) | 2 | 0 | 1 | BR-05 | D15 |
| FR-30 | Stock by location | [`inventory/fr30_stock_by_location`](../src/main/java/lk/timbertrack/inventory/fr30_stock_by_location/README.md) | 1 | 0 | 1 |  | D15 |
| FR-31 | Stock movements and adjustments | [`inventory/fr31_stock_movements`](../src/main/java/lk/timbertrack/inventory/fr31_stock_movements/README.md) | 2 | 2 | 1 | BR-05, BR-07, BR-09 | D16 |
| FR-32 | Stock take and alerts | [`inventory/fr32_stock_take_alerts`](../src/main/java/lk/timbertrack/inventory/fr32_stock_take_alerts/README.md) | 1 | 2 | 1 | BR-07, BR-09 | D16 |
| FR-33 | Traceability | [`inventory/fr33_traceability`](../src/main/java/lk/timbertrack/inventory/fr33_traceability/README.md) | 0 | 0 | 1 | BR-03 | D10 |
| FR-34 | Stock valuation | [`inventory/fr34_stock_valuation`](../src/main/java/lk/timbertrack/inventory/fr34_stock_valuation/README.md) | 1 | 0 | 1 |  | D15 |
| FR-35 | Customers | [`sales/fr35_customers`](../src/main/java/lk/timbertrack/sales/fr35_customers/README.md) | 1 | 0 | 0 | BR-08 | D17 |
| FR-36 | Quotations and orders | [`sales/fr36_quotations_orders`](../src/main/java/lk/timbertrack/sales/fr36_quotations_orders/README.md) | 2 | 5 | 1 | BR-05, BR-07, BR-08 | D17 |
| FR-37 | Pricing | [`sales/fr37_pricing`](../src/main/java/lk/timbertrack/sales/fr37_pricing/README.md) | 1 | 3 | 0 | BR-07 | D17 |
| FR-38 | Dispatch | [`sales/fr38_dispatch`](../src/main/java/lk/timbertrack/sales/fr38_dispatch/README.md) | 1 | 3 | 1 | BR-05, BR-08 | D18 |
| FR-39 | Invoicing and payments | [`sales/fr39_invoicing_payments`](../src/main/java/lk/timbertrack/sales/fr39_invoicing_payments/README.md) | 2 | 4 | 2 | BR-07, BR-09 | D19 |
| FR-40 | Credit control | [`sales/fr40_credit_control`](../src/main/java/lk/timbertrack/sales/fr40_credit_control/README.md) | 2 | 2 | 3 | BR-07, BR-08 | D19 |
| FR-41 | Returns and complaints | [`sales/fr41_returns_complaints`](../src/main/java/lk/timbertrack/sales/fr41_returns_complaints/README.md) | 2 | 8 | 0 | BR-07, BR-09 | D20 |
| FR-42 | Customer portal (WR-09) | [`sales/fr42_customer_portal`](../src/main/java/lk/timbertrack/sales/fr42_customer_portal/README.md) | 0 | 0 | 5 |  | D20 |
| FR-43 | Export sales | [`sales/fr43_export_sales`](../src/main/java/lk/timbertrack/sales/fr43_export_sales/README.md) | 1 | 5 | 0 | BR-12 | D18 |
| FR-44 | Suppliers and purchase orders | [`procurement/fr44_suppliers_purchase_orders`](../src/main/java/lk/timbertrack/procurement/fr44_suppliers_purchase_orders/README.md) | 2 | 5 | 0 | BR-07 | D21 |
| FR-45 | Goods received | [`procurement/fr45_goods_received`](../src/main/java/lk/timbertrack/procurement/fr45_goods_received/README.md) | 1 | 1 | 0 | BR-05 | D21 |
| FR-46 | Costing | [`finance/fr46_costing`](../src/main/java/lk/timbertrack/finance/fr46_costing/README.md) | 2 | 2 | 1 | BR-07 | D21 |
| FR-47 | Wages | [`finance/fr47_wages`](../src/main/java/lk/timbertrack/finance/fr47_wages/README.md) | 2 | 3 | 0 | BR-07, BR-10 | D22 |
| FR-48 | Accounting export | [`finance/fr48_accounting_export`](../src/main/java/lk/timbertrack/finance/fr48_accounting_export/README.md) | 2 | 1 | 1 | BR-07 | D22 |
| FR-49 | Profitability | [`finance/fr49_profitability`](../src/main/java/lk/timbertrack/finance/fr49_profitability/README.md) | 1 | 0 | 1 |  | D22 |
| FR-50 | Permit utilisation report | [`reporting/fr50_permit_utilization`](../src/main/java/lk/timbertrack/reporting/fr50_permit_utilization/README.md) | 0 | 0 | 1 |  | D04 |
| FR-51 | Felling and production report | [`reporting/fr51_felling_production`](../src/main/java/lk/timbertrack/reporting/fr51_felling_production/README.md) | 0 | 0 | 1 | BR-14 | D08 |
| FR-52 | Inventory ageing report | [`reporting/fr52_inventory_ageing`](../src/main/java/lk/timbertrack/reporting/fr52_inventory_ageing/README.md) | 0 | 0 | 1 |  | D15 |
| FR-53 | Sales and receivables report | [`reporting/fr53_sales_receivables`](../src/main/java/lk/timbertrack/reporting/fr53_sales_receivables/README.md) | 0 | 0 | 1 |  | D18 |
| FR-54 | Traceability audit report | [`reporting/fr54_traceability_audit`](../src/main/java/lk/timbertrack/reporting/fr54_traceability_audit/README.md) | 0 | 0 | 1 | BR-03 | D10 |
| FR-55 | Export and scheduled reports | [`reporting/fr55_export_scheduled`](../src/main/java/lk/timbertrack/reporting/fr55_export_scheduled/README.md) | 2 | 0 | 2 |  | Lead B - @Pasinduteshan7 |
| WR-02 | Dashboards (WR-02) | [`reporting/wr02_dashboard`](../src/main/java/lk/timbertrack/reporting/wr02_dashboard/README.md) | 0 | 0 | 1 |  | Lead B - @Pasinduteshan7 |
| WR-03 | Global search (WR-03) | [`reporting/wr03_search`](../src/main/java/lk/timbertrack/reporting/wr03_search/README.md) | 0 | 0 | 1 |  | D01 |

Frontend folders: `src/modules/<frontend folder>` in timber-frontend, listed in each package README.
