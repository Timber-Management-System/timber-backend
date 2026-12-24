package lk.timbertrack.sawmill.fr26_production_output.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import lk.timbertrack.businessrules.br14_yield_wastage.YieldWastageRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.sawmill.fr26_production_output.api.dto.ProductionSheet;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-26 page: save the sawn lines and wastage of a processing order. Saving the output posts it (BR-14) and adds the
 * sawn timber to stock; re-opening takes that stock out again with a reason (BR-09). Rows are reused, never deleted.
 */
@Service
public class ProductionSheetService {

    private static final int REASON_MIN = 10;

    private final JdbcTemplate jdbc;
    private final ReferenceGenerator references;
    private final AuditService audit;
    private final ObjectMapper json;

    public ProductionSheetService(JdbcTemplate jdbc, ReferenceGenerator references, AuditService audit, ObjectMapper json) {
        this.jdbc = jdbc;
        this.references = references;
        this.audit = audit;
        this.json = json;
    }

    private record Order(long id, String status, Long locationId, Long machineId) {
    }

    private record Head(long id, String batchNo, String status, String history) {
    }

    @Transactional(readOnly = true)
    public List<ProductionSheet.Order> orders() {
        return jdbc.query("""
                SELECT o.id, o.order_no, COALESCE(o.planned_date, o.created_at::date) AS day, l.name AS location,
                       u.full_name AS operator, o.status, o.machine_id,
                       string_agg(lg.log_no, ',' ORDER BY lg.log_no) AS logs,
                       string_agg(DISTINCT sp.common_name, ', ') AS species,
                       sum(i.volume_m3) AS volume
                  FROM sawmill.processing_orders o
                  JOIN sawmill.processing_inputs i ON i.order_id = o.id AND NOT i.voided
                  JOIN felling.logs lg ON lg.id = i.log_id
                  LEFT JOIN inventory.stock_items s ON s.log_id = lg.id
                  LEFT JOIN admin.species sp ON sp.id = s.species_id
                  LEFT JOIN inventory.locations l ON l.id = o.location_id
                  LEFT JOIN auth.users u ON u.id = o.operator_id
                 WHERE o.status <> 'CANCELLED'
                 GROUP BY o.id, l.name, u.full_name
                 ORDER BY day DESC, o.order_no DESC
                """, (rs, i) -> new ProductionSheet.Order(rs.getLong("id"), rs.getString("order_no"),
                        rs.getDate("day") == null ? null : rs.getDate("day").toLocalDate(), rs.getString("location"),
                        rs.getString("operator"), rs.getString("status"),
                        Arrays.asList(rs.getString("logs").split(",")), rs.getString("species"),
                        rs.getBigDecimal("volume"), rs.getObject("machine_id", Long.class)));
    }

    @Transactional(readOnly = true)
    public ProductionSheet.View sheet(long orderId) {
        return view(order(orderId, false), head(orderId));
    }

    @Transactional
    public ProductionSheet.View saveDraft(long orderId, ProductionSheet.Input input) {
        Order order = order(orderId, true);
        Head head = head(orderId);
        requireDraft(head);
        write(order, head, input);
        return view(order(orderId, false), head(orderId));
    }

    /** Saves the given lines, checks them (BR-14) and posts the output to stock. */
    @Transactional
    public ProductionSheet.View post(long orderId, ProductionSheet.Input input) {
        Order order = order(orderId, true);
        Head head = head(orderId);
        requireDraft(head);
        write(order, head, input);
        post(order, head(orderId));
        return view(order(orderId, false), head(orderId));
    }

    /** Posts a draft that was entered through the generic output endpoints. */
    @Transactional
    public void postStored(long outputId) {
        List<Long> orderIds = jdbc.queryForList(
                "SELECT order_id FROM sawmill.production_outputs WHERE id = ?", Long.class, outputId);
        if (orderIds.isEmpty()) {
            throw new NotFoundException("sawmill.production_outputs", outputId);
        }
        if (orderIds.get(0) == null) {
            throw invalid("The output has no processing order.");
        }
        Order order = order(orderIds.get(0), true);
        Head head = jdbc.queryForObject("""
                SELECT id, batch_no, status, history::text AS history FROM sawmill.production_outputs WHERE id = ?
                """, (rs, i) -> new Head(rs.getLong("id"), rs.getString("batch_no"), rs.getString("status"),
                        rs.getString("history")), outputId);
        requireDraft(head);
        post(order, head);
    }

    @Transactional
    public ProductionSheet.View reopen(long orderId, ProductionSheet.Reopen body) {
        Order order = order(orderId, true);
        Head head = head(orderId);
        if (head == null || !head.status().equals("POSTED")) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Only a saved output can be re-opened.");
        }
        String reason = body.reason() == null ? "" : body.reason().trim();
        if (reason.length() < REASON_MIN) {
            throw invalid("Give a reason of at least " + REASON_MIN + " characters.");
        }
        Long user = CurrentUser.idOrNull();
        jdbc.query("""
                SELECT s.id, s.item_code, s.location_id, s.on_hand_m3, s.reserved_m3, s.on_hand_qty, s.reserved_qty,
                       p.volume_m3, p.pieces
                  FROM sawmill.production_output_lines p JOIN inventory.stock_items s ON s.id = p.stock_item_id
                 WHERE p.output_id = ? AND p.volume_m3 > 0
                   FOR UPDATE OF s
                """, rs -> {
            BigDecimal volume = rs.getBigDecimal("volume_m3");
            int pieces = rs.getInt("pieces");
            if (rs.getBigDecimal("on_hand_m3").subtract(rs.getBigDecimal("reserved_m3")).compareTo(volume) < 0
                    || rs.getInt("on_hand_qty") - rs.getInt("reserved_qty") < pieces) {
                throw new ApiException(PlatformErrorCode.DATA_CONFLICT,
                        "Timber of " + rs.getString("item_code") + " is already reserved or used. Adjust stock instead.");
            }
            jdbc.update("""
                    UPDATE inventory.stock_items SET on_hand_m3 = on_hand_m3 - ?, on_hand_qty = on_hand_qty - ?,
                           version = version + 1, updated_at = now(), updated_by = ? WHERE id = ?
                    """, volume, pieces, user, rs.getLong("id"));
            movement(rs.getLong("id"), "ADJUST", -1, volume, rs.getObject("location_id", Long.class),
                    "Production output re-opened: " + reason, head);
        }, head.id());
        jdbc.update("""
                UPDATE sawmill.production_outputs SET status = 'DRAFT', history = ?::jsonb, version = version + 1,
                       updated_at = now(), updated_by = ? WHERE id = ?
                """, history(head.history(), "REOPENED", reason), user, head.id());
        audit.record("REOPEN", "sawmill.production_outputs", head.id(), "POSTED", reason);
        return view(order, head(orderId));
    }

    private void post(Order order, Head head) {
        if (!Set.of("IN_PROGRESS", "COMPLETED").contains(order.status())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS,
                    "Start the processing order (issue its logs) before saving the output.");
        }
        List<ProductionSheet.Line> lines = lines(head.id());
        if (lines.isEmpty()) {
            throw invalid("Add at least one output line.");
        }
        for (ProductionSheet.Line line : lines) {
            if (blank(line.species()) || blank(line.grade()) || blank(line.size()) || line.pieces() == null
                    || line.pieces() <= 0 || line.volumeM3() == null || line.volumeM3().signum() <= 0) {
                throw invalid("Every line needs species, grade, size, pieces and volume.");
            }
        }
        BigDecimal in = jdbc.queryForObject(
                "SELECT COALESCE(sum(volume_m3), 0) FROM sawmill.processing_inputs WHERE order_id = ? AND NOT voided",
                BigDecimal.class, order.id());
        if (in.signum() <= 0) {
            throw invalid("The processing order has no input logs.");
        }
        BigDecimal out = lines.stream().map(ProductionSheet.Line::volumeM3).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (out.compareTo(in) > 0) {
            throw invalid("Output " + out.toPlainString() + " m3 is more than the input " + in.toPlainString() + " m3.");
        }
        BigDecimal waste = jdbc.queryForObject(
                "SELECT COALESCE(sum(volume_m3), 0) FROM sawmill.production_wastage WHERE output_id = ?",
                BigDecimal.class, head.id());
        YieldWastageRule.check(in, out, waste, null);

        Long user = CurrentUser.idOrNull();
        List<Long> lineIds = jdbc.queryForList(
                "SELECT id FROM sawmill.production_output_lines WHERE output_id = ? AND volume_m3 > 0 ORDER BY id",
                Long.class, head.id());
        for (int i = 0; i < lineIds.size(); i++) {
            ProductionSheet.Line line = lines.get(i);
            Long species = species(line.species());
            Long item = jdbc.queryForObject("SELECT stock_item_id FROM sawmill.production_output_lines WHERE id = ?",
                    Long.class, lineIds.get(i));
            if (item == null) {
                item = jdbc.queryForObject("""
                        INSERT INTO inventory.stock_items (item_code, item_type, species_id, grade, size, location_id,
                               batch_no, status, created_by, updated_by)
                        VALUES (?, 'SAWN', ?, ?, ?, ?, ?, 'AVAILABLE', ?, ?) RETURNING id
                        """, Long.class, references.next("FT"), species, line.grade(), line.size(), order.locationId(),
                        head.batchNo(), user, user);
                jdbc.update("UPDATE sawmill.production_output_lines SET stock_item_id = ? WHERE id = ?", item,
                        lineIds.get(i));
            }
            jdbc.update("""
                    UPDATE inventory.stock_items SET species_id = ?, grade = ?, size = ?, on_hand_m3 = on_hand_m3 + ?,
                           on_hand_qty = on_hand_qty + ?, version = version + 1, updated_at = now(), updated_by = ?
                     WHERE id = ?
                    """, species, line.grade(), line.size(), line.volumeM3(), line.pieces(), user, item);
            movement(item, "RECEIVE", 1, line.volumeM3(), order.locationId(), "Production output", head);
        }
        jdbc.update("""
                UPDATE sawmill.production_outputs SET status = 'POSTED', total_m3 = ?, recovery_pct = ?, produced_on = ?,
                       history = ?::jsonb, version = version + 1, updated_at = now(), updated_by = ? WHERE id = ?
                """, out, out.multiply(BigDecimal.valueOf(100)).divide(in, 2, RoundingMode.HALF_UP),
                Date.valueOf(CompanyClock.today()), history(head.history(), "SAVED", ""), user, head.id());
        // Puts the batch in the FR-28 queue.
        jdbc.update("""
                INSERT INTO sawmill.quality_inspections (inspection_no, output_id, processing_order_id, batch_no, status,
                       grade_assigned, created_by, updated_by)
                SELECT ?, ?, ?, ?, 'PENDING', 'NOT_GRADED', ?, ?
                 WHERE NOT EXISTS (SELECT 1 FROM sawmill.quality_inspections WHERE output_id = ?)
                """, references.next("QI"), head.id(), order.id(), head.batchNo(), user, user, head.id());
        audit.record("POST", "sawmill.production_outputs", head.id(), "DRAFT", "POSTED");
    }

    private void movement(long itemId, String type, int direction, BigDecimal volume, Long locationId, String reason,
            Head head) {
        Long user = CurrentUser.idOrNull();
        jdbc.update("""
                INSERT INTO inventory.stock_movements (movement_no, item_id, type, from_location_id, to_location_id,
                       quantity_m3, direction, reason, reference_type, reference_id, reference_no, status, posted_at,
                       posted_by, created_by, updated_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'PRODUCTION_OUTPUT', ?, ?, 'POSTED', now(), ?, ?, ?)
                """, references.next("MV"), itemId, type, direction < 0 ? locationId : null,
                direction > 0 ? locationId : null, volume, (short) direction, reason, head.id(), head.batchNo(),
                user, user, user);
    }

    private void write(Order order, Head head, ProductionSheet.Input input) {
        if (order.status().equals("CANCELLED")) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "The processing order is cancelled.");
        }
        Long user = CurrentUser.idOrNull();
        long outputId = head != null ? head.id() : jdbc.queryForObject("""
                INSERT INTO sawmill.production_outputs (output_no, order_id, batch_no, produced_on, status,
                       created_by, updated_by)
                VALUES (?, ?, ?, ?, 'DRAFT', ?, ?) RETURNING id
                """, Long.class, references.next("OUT"), order.id(), references.next("BATCH"),
                Date.valueOf(CompanyClock.today()), user, user);
        if (input.machineId() != null) {
            if (jdbc.queryForObject("SELECT count(*) FROM sawmill.machines WHERE id = ?", Integer.class,
                    input.machineId()) == 0) {
                throw invalid("Unknown machine.");
            }
            jdbc.update("UPDATE sawmill.processing_orders SET machine_id = ? WHERE id = ?", input.machineId(), order.id());
        }

        List<ProductionSheet.Line> lines = input.lines() == null ? List.of() : input.lines();
        List<Long> ids = jdbc.queryForList(
                "SELECT id FROM sawmill.production_output_lines WHERE output_id = ? ORDER BY id", Long.class, outputId);
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < Math.max(lines.size(), ids.size()); i++) {
            ProductionSheet.Line line = i < lines.size() ? lines.get(i) : null;
            if (line != null && (negative(line.volumeM3()) || (line.pieces() != null && line.pieces() < 0))) {
                throw invalid("Volumes and pieces cannot be negative.");
            }
            String product = line == null ? null : line.species();
            String grade = line == null ? null : line.grade();
            String size = line == null ? null : line.size();
            int pieces = line == null || line.pieces() == null ? 0 : line.pieces();
            BigDecimal volume = line == null || line.volumeM3() == null ? BigDecimal.ZERO : line.volumeM3();
            total = total.add(volume);
            if (i < ids.size()) {
                jdbc.update("""
                        UPDATE sawmill.production_output_lines SET product = ?, grade = ?, size = ?, pieces = ?,
                               volume_m3 = ?, version = version + 1, updated_at = now(), updated_by = ? WHERE id = ?
                        """, product, grade, size, pieces, volume, user, ids.get(i));
            } else {
                jdbc.update("""
                        INSERT INTO sawmill.production_output_lines (output_id, product, grade, size, pieces, volume_m3,
                               created_by, updated_by) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                        """, outputId, product, grade, size, pieces, volume, user, user);
            }
        }
        for (ProductionSheet.Waste waste : input.wastage() == null ? List.<ProductionSheet.Waste>of() : input.wastage()) {
            if (waste.volumeM3() == null || negative(waste.volumeM3())) {
                throw invalid("Wastage volumes cannot be negative.");
            }
            String disposal = waste.byProduct() ? "BY_PRODUCT" : "WASTE";
            int updated = jdbc.update("""
                    UPDATE sawmill.production_wastage SET volume_m3 = ?, disposal = ?, version = version + 1,
                           updated_at = now(), updated_by = ? WHERE output_id = ? AND type = ?
                    """, waste.volumeM3(), disposal, user, outputId, waste.type());
            if (updated == 0) {
                jdbc.update("""
                        INSERT INTO sawmill.production_wastage (output_id, type, volume_m3, disposal, created_by, updated_by)
                        VALUES (?, ?, ?, ?, ?, ?)
                        """, outputId, waste.type(), waste.volumeM3(), disposal, user, user);
            }
        }
        jdbc.update("""
                UPDATE sawmill.production_outputs SET total_m3 = ?, version = version + 1, updated_at = now(),
                       updated_by = ? WHERE id = ?
                """, total, user, outputId);
    }

    private ProductionSheet.View view(Order order, Head head) {
        if (head == null) {
            return new ProductionSheet.View(order.id(), null, order.machineId(), List.of(), List.of(), "DRAFT", List.of());
        }
        List<ProductionSheet.Waste> wastage = jdbc.query(
                "SELECT type, volume_m3, disposal FROM sawmill.production_wastage WHERE output_id = ? ORDER BY id",
                (rs, i) -> new ProductionSheet.Waste(rs.getString("type"), rs.getBigDecimal("volume_m3"),
                        "BY_PRODUCT".equals(rs.getString("disposal"))), head.id());
        return new ProductionSheet.View(order.id(), head.batchNo(), order.machineId(), lines(head.id()), wastage,
                head.status().equals("POSTED") ? "SAVED" : "DRAFT", events(head.history()));
    }

    /** Lines in use. A row emptied by a later edit has no pieces and no volume. */
    private List<ProductionSheet.Line> lines(long outputId) {
        return jdbc.query("""
                SELECT product, grade, size, pieces, volume_m3 FROM sawmill.production_output_lines
                 WHERE output_id = ? AND (product IS NOT NULL OR volume_m3 > 0) ORDER BY id
                """, (rs, i) -> new ProductionSheet.Line(rs.getString("product"), rs.getString("grade"),
                        rs.getString("size"), rs.getInt("pieces"), rs.getBigDecimal("volume_m3")), outputId);
    }

    private Order order(long id, boolean lock) {
        List<Order> found = jdbc.query(
                "SELECT id, status, location_id, machine_id FROM sawmill.processing_orders WHERE id = ?"
                        + (lock ? " FOR UPDATE" : ""),
                (rs, i) -> new Order(rs.getLong("id"), rs.getString("status"), rs.getObject("location_id", Long.class),
                        rs.getObject("machine_id", Long.class)), id);
        if (found.isEmpty()) {
            throw new NotFoundException("sawmill.processing_orders", id);
        }
        return found.get(0);
    }

    private Head head(long orderId) {
        List<Head> found = jdbc.query("""
                SELECT id, batch_no, status, history::text AS history FROM sawmill.production_outputs
                 WHERE order_id = ? ORDER BY id LIMIT 1
                """, (rs, i) -> new Head(rs.getLong("id"), rs.getString("batch_no"), rs.getString("status"),
                        rs.getString("history")), orderId);
        return found.isEmpty() ? null : found.get(0);
    }

    private Long species(String name) {
        List<Long> found = jdbc.queryForList(
                "SELECT id FROM admin.species WHERE lower(common_name) = lower(?) ORDER BY id", Long.class, name.trim());
        if (found.isEmpty()) {
            throw invalid("Unknown species \"" + name.trim() + "\". Add it under Admin, Master data first.");
        }
        return found.get(0);
    }

    private List<ProductionSheet.Event> events(String history) {
        try {
            return json.readValue(history, new TypeReference<List<ProductionSheet.Event>>() { });
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private String history(String current, String action, String note) {
        List<ProductionSheet.Event> events = new ArrayList<>(events(current));
        List<String> name = jdbc.queryForList("SELECT full_name FROM auth.users WHERE id = ?", String.class,
                CurrentUser.idOrNull());
        events.add(new ProductionSheet.Event(action, name.isEmpty() ? "" : name.get(0), Instant.now().toString(), note));
        try {
            return json.writeValueAsString(events);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void requireDraft(Head head) {
        if (head != null && head.status().equals("POSTED")) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Re-open the output before changing it.");
        }
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static boolean negative(BigDecimal value) {
        return value != null && value.signum() < 0;
    }

    private static ApiException invalid(String message) {
        return new ApiException(PlatformErrorCode.VALIDATION_FAILED, message);
    }
}
