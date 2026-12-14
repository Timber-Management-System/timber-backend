package lk.timbertrack.businessrules.br09_no_delete;

/**
 * BR-09 no delete, adjust only. Records are never deleted: they are cancelled, voided, deactivated or corrected
 * with an adjustment. Enforced by NoDeleteFilter (405 on every DELETE), by the database user having no DELETE
 * grant, and by append-only triggers on admin.audit_log and inventory.stock_movements.
 */
public final class NoDeletePolicy {

    public static final String MESSAGE = "BR-09: records are never deleted. Cancel, void, deactivate or adjust instead.";

    private NoDeletePolicy() {
    }
}
