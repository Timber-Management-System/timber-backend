package lk.timbertrack.sales.fr41_returns_complaints.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Puts the accepted timber of a return back into stock (FR-31): a stock line RET-&lt;case no&gt; in the RETURNS
 * location and a posted RECEIVE movement that points back at the case (reference_type SALES_CASE). Restocked timber
 * keeps the grade of the invoice line; re-graded timber goes in as grade C. Each case is received once, so BR-05 (no
 * negative stock) and BR-09 (posted movements are never changed) hold.
 *
 * <p>It writes the inventory tables with SQL, as the FR-31 movement service has no API for receipts yet. When FR-31
 * adds one, call it from here instead.
 */
@Service
public class ReturnStockReceipt {

    /** Location for returned goods; created on first use. */
    public static final String RETURNS_LOCATION = "RETURNS";
    /** Grade of re-graded returns. */
    public static final String REGRADE_GRADE = "C";

    private final NamedParameterJdbcTemplate jdbc;
    private final ReferenceGenerator references;
    private final AuditService audit;

    public ReturnStockReceipt(NamedParameterJdbcTemplate jdbc, ReferenceGenerator references, AuditService audit) {
        this.jdbc = jdbc;
        this.references = references;
        this.audit = audit;
    }

    /**
     * Receives the accepted quantity of the case into stock and stores the movement on its inspection. Does nothing when
     * nothing was accepted or the case was already received. Returns the movement id, or null.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public Long receive(long caseId, boolean regrade) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT k.case_no, ci.id AS inspection_id, ci.accepted_m3, ci.stock_movement_id
                  FROM sales.cases k JOIN sales.case_inspections ci ON ci.case_id = k.id
                 WHERE k.id = :case
                 FOR NO KEY UPDATE OF ci
                """, new MapSqlParameterSource("case", caseId));
        if (rows.isEmpty() || rows.get(0).get("stock_movement_id") != null) {
            return null;
        }
        Map<String, Object> row = rows.get(0);
        BigDecimal accepted = (BigDecimal) row.get("accepted_m3");
        if (accepted == null || accepted.signum() <= 0) {
            return null;
        }
        String caseNo = (String) row.get("case_no");
        Map<String, Object> item = jdbc.queryForList("""
                SELECT COALESCE(ci.description, l.description, l.species_name) AS description, l.species_id, l.grade,
                       COALESCE(ci.unit_price, l.unit_price) AS unit_price
                  FROM sales.case_items ci LEFT JOIN sales.invoice_lines l ON l.id = ci.invoice_line_id
                 WHERE ci.case_id = :case
                 ORDER BY ci.id
                 LIMIT 1
                """, new MapSqlParameterSource("case", caseId)).stream().findFirst().orElse(Map.of());
        Long user = CurrentUser.idOrNull();
        long location = returnsLocation(user);
        String grade = regrade ? REGRADE_GRADE : (String) item.get("grade");
        MapSqlParameterSource p = new MapSqlParameterSource("code", "RET-" + caseNo).addValue("species", item.get("species_id"))
                .addValue("grade", grade).addValue("size", item.get("description")).addValue("location", location)
                .addValue("qty", accepted).addValue("cost", item.get("unit_price")).addValue("batch", caseNo).addValue("user", user);
        Long stockItem = jdbc.queryForObject("""
                INSERT INTO inventory.stock_items (item_code, item_type, species_id, grade, size, location_id, batch_no, on_hand_m3,
                                                   unit_cost, status, created_by, updated_by)
                VALUES (:code, 'SAWN', :species, :grade, :size, :location, :batch, :qty, :cost, 'AVAILABLE', :user, :user)
                ON CONFLICT (item_code) DO UPDATE
                   SET on_hand_m3 = inventory.stock_items.on_hand_m3 + EXCLUDED.on_hand_m3, grade = EXCLUDED.grade,
                       updated_at = now(), updated_by = EXCLUDED.updated_by, version = inventory.stock_items.version + 1
                RETURNING id
                """, p, Long.class);
        String reason = regrade ? "Customer return " + caseNo + ", re-graded to " + REGRADE_GRADE
                : "Customer return " + caseNo + ", back to stock";
        Long movement = jdbc.queryForObject("""
                INSERT INTO inventory.stock_movements (movement_no, item_id, type, to_location_id, quantity_m3, direction, reason,
                                                       reference_type, reference_id, status, posted_at, posted_by, created_by, updated_by)
                VALUES (:no, :item, 'RECEIVE', :location, :qty, 1, :reason, 'SALES_CASE', :case, 'POSTED', now(), :user, :user, :user)
                RETURNING id
                """, new MapSqlParameterSource("no", references.next("MV")).addValue("item", stockItem).addValue("location", location)
                .addValue("qty", accepted).addValue("reason", reason).addValue("case", caseId).addValue("user", user), Long.class);
        jdbc.update("""
                UPDATE sales.case_inspections SET stock_movement_id = :movement, updated_at = now(), updated_by = :user,
                       version = version + 1
                 WHERE id = :id
                """, new MapSqlParameterSource("movement", movement).addValue("user", user).addValue("id", row.get("inspection_id")));
        audit.record("RECEIVE", "inventory.stock_movements", movement, null,
                Map.of("caseNo", caseNo, "stockItemId", stockItem, "quantityM3", accepted, "grade", grade == null ? "" : grade));
        return movement;
    }

    private long returnsLocation(Long user) {
        jdbc.update("""
                INSERT INTO inventory.locations (code, name, type, active, created_by, updated_by)
                VALUES (:code, 'Returns bay', 'RETURNS', true, :user, :user)
                ON CONFLICT (code) DO NOTHING
                """, new MapSqlParameterSource("code", RETURNS_LOCATION).addValue("user", user));
        return jdbc.queryForObject("SELECT id FROM inventory.locations WHERE code = :code",
                new MapSqlParameterSource("code", RETURNS_LOCATION), Long.class);
    }
}
