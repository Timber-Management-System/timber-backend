-- BR-09 append-only tables: rows are added, never changed or removed.
CREATE TRIGGER trg_audit_log_append_only
    BEFORE UPDATE OR DELETE ON admin.audit_log
    FOR EACH ROW EXECUTE FUNCTION admin.forbid_update_delete();

CREATE TRIGGER trg_stock_movements_append_only
    BEFORE UPDATE OR DELETE ON inventory.stock_movements
    FOR EACH ROW EXECUTE FUNCTION admin.forbid_update_delete();

-- Useful indexes for the busiest lists.
CREATE INDEX ix_audit_log_at ON admin.audit_log (at DESC);
CREATE INDEX ix_audit_log_entity ON admin.audit_log (entity_type, entity_id);
CREATE INDEX ix_notifications_unread ON admin.notifications (user_id) WHERE read_at IS NULL;
CREATE INDEX ix_stock_movements_posted_at ON inventory.stock_movements (posted_at DESC);
CREATE INDEX ix_felling_permits_expires_on ON licence.felling_permits (expires_on);
CREATE INDEX ix_company_licences_expires_on ON licence.company_licences (expires_on);
CREATE INDEX ix_invoices_due_date ON sales.invoices (due_date) WHERE status = 'ISSUED';
