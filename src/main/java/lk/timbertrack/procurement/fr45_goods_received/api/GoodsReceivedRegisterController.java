package lk.timbertrack.procurement.fr45_goods_received.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Goods received notes as the screens show them: with PO number, supplier name and quantities. */
@RestController
@Tag(name = "FR-45 Goods received", description = "Register of goods received notes")
@RequestMapping(ApiPaths.V1 + "/procurement/goods-received-register")
public class GoodsReceivedRegisterController {

    public record Item(String name, BigDecimal ordered, BigDecimal received, BigDecimal rejected, String unit) {
    }

    public record Note(Long id, String grnNo, String poNo, String supplierName, LocalDate receivedOn, String status,
            String deliveryRef, String notes, long version, BigDecimal quantity, List<Item> items) {
    }

    private static final String SELECT = """
            SELECT g.id, g.grn_no, o.po_no, s.name AS supplier_name, g.received_on, g.status, g.delivery_ref, g.notes,
                   g.version,
                   coalesce((SELECT sum(l.qty_received) FROM procurement.goods_received_lines l WHERE l.grn_id = g.id), 0)
                       AS quantity
              FROM procurement.goods_received g
              LEFT JOIN procurement.purchase_orders o ON o.id = g.po_id
              LEFT JOIN procurement.suppliers s ON s.id = g.supplier_id
            """;

    private final JdbcTemplate jdbc;

    public GoodsReceivedRegisterController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    @RequirePermission(area = Area.PROCUREMENT, action = Action.READ)
    @Operation(summary = "List goods received notes, newest first (without items)")
    public List<Note> list() {
        return notes(" ORDER BY g.received_on DESC NULLS LAST, g.id DESC", List.of());
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.PROCUREMENT, action = Action.READ)
    public Note get(@PathVariable Long id) {
        List<Item> items = jdbc.query("""
                SELECT p.description, p.quantity, l.qty_received, l.qty_rejected, p.unit
                  FROM procurement.goods_received_lines l
                  LEFT JOIN procurement.purchase_order_lines p ON p.id = l.po_line_id
                 WHERE l.grn_id = ? ORDER BY l.id
                """, (rs, i) -> new Item(rs.getString("description"), rs.getBigDecimal("quantity"),
                        rs.getBigDecimal("qty_received"), rs.getBigDecimal("qty_rejected"), rs.getString("unit")), id);
        return notes(" WHERE g.id = ?", items, id).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("procurement.goods_received", id));
    }

    private List<Note> notes(String tail, List<Item> items, Object... args) {
        return jdbc.query(SELECT + tail, (rs, i) -> new Note(rs.getLong("id"), rs.getString("grn_no"),
                rs.getString("po_no"), rs.getString("supplier_name"),
                rs.getDate("received_on") == null ? null : rs.getDate("received_on").toLocalDate(), rs.getString("status"),
                rs.getString("delivery_ref"), rs.getString("notes"), rs.getLong("version"), rs.getBigDecimal("quantity"),
                items), args);
    }
}
