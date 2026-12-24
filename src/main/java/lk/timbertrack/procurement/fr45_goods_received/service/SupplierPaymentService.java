package lk.timbertrack.procurement.fr45_goods_received.service;

import java.util.List;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.SupplierPaymentInput;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.SupplierPaymentView;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-45 payments to suppliers. A payment is recorded as PENDING or PAID, and a pending one can be marked paid. */
@Service
public class SupplierPaymentService {

    private static final String TABLE = "procurement.supplier_payments";

    private static final String SELECT = """
            SELECT p.id, p.payment_no, p.supplier_id, s.name AS supplier_name, p.po_id, o.po_no, p.paid_on, p.amount,
                   p.method, p.reference, p.notes, p.status, p.version
              FROM procurement.supplier_payments p
              JOIN procurement.suppliers s ON s.id = p.supplier_id
              LEFT JOIN procurement.purchase_orders o ON o.id = p.po_id
            """;

    private static final RowMapper<SupplierPaymentView> VIEW = (rs, i) -> new SupplierPaymentView(rs.getLong("id"),
            rs.getString("payment_no"), rs.getLong("supplier_id"), rs.getString("supplier_name"),
            rs.getObject("po_id", Long.class), rs.getString("po_no"), rs.getDate("paid_on").toLocalDate(),
            rs.getBigDecimal("amount"), rs.getString("method"), rs.getString("reference"), rs.getString("notes"),
            rs.getString("status"), rs.getLong("version"));

    private final JdbcTemplate jdbc;
    private final ReferenceGenerator references;
    private final AuditService audit;

    public SupplierPaymentService(JdbcTemplate jdbc, ReferenceGenerator references, AuditService audit) {
        this.jdbc = jdbc;
        this.references = references;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<SupplierPaymentView> list() {
        return jdbc.query(SELECT + " ORDER BY p.paid_on DESC, p.id DESC", VIEW);
    }

    @Transactional(readOnly = true)
    public SupplierPaymentView get(long id) {
        return jdbc.query(SELECT + " WHERE p.id = ?", VIEW, id).stream().findFirst()
                .orElseThrow(() -> new NotFoundException(TABLE, id));
    }

    @Transactional
    public SupplierPaymentView create(SupplierPaymentInput in) {
        Integer supplier = jdbc.queryForObject("SELECT count(*) FROM procurement.suppliers WHERE id = ?", Integer.class,
                in.supplierId());
        if (supplier == null || supplier == 0) {
            throw new NotFoundException("procurement.suppliers", in.supplierId());
        }
        if (in.poId() != null) {
            Integer order = jdbc.queryForObject(
                    "SELECT count(*) FROM procurement.purchase_orders WHERE id = ? AND supplier_id = ?", Integer.class,
                    in.poId(), in.supplierId());
            if (order == null || order == 0) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "That purchase order is not from this supplier.");
            }
        }
        Long user = CurrentUser.idOrNull();
        Long id = jdbc.queryForObject("""
                INSERT INTO procurement.supplier_payments (payment_no, supplier_id, po_id, paid_on, amount, method,
                       reference, notes, status, created_by, updated_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, references.next("SPAY"), in.supplierId(), in.poId(), in.paidOn(), in.amount(),
                in.method().trim(), in.reference(), in.notes(), in.status(), user, user);
        SupplierPaymentView created = get(id);
        audit.record("CREATE", TABLE, id, null, created);
        return created;
    }

    @Transactional
    public SupplierPaymentView markPaid(long id, ActionRequest body) {
        SupplierPaymentView before = get(id);
        int updated = jdbc.update("""
                UPDATE procurement.supplier_payments SET status = 'PAID', version = version + 1, updated_at = now(),
                       updated_by = ? WHERE id = ? AND status = 'PENDING' AND version = ?
                """, CurrentUser.idOrNull(), id, body.version());
        if (updated == 0) {
            throw new ApiException(PlatformErrorCode.DATA_CONFLICT, "The payment was changed or is already paid.");
        }
        SupplierPaymentView after = get(id);
        audit.record("MARK_PAID", TABLE, id, before, after);
        return after;
    }
}
