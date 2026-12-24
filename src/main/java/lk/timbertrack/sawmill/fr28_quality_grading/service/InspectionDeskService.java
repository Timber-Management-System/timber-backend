package lk.timbertrack.sawmill.fr28_quality_grading.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.sawmill.fr28_quality_grading.api.dto.InspectionDesk;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-28 page: grade a production batch. The checklist and timber details are kept in the defects JSON column. */
@Service
public class InspectionDeskService {

    private static final Set<String> GRADES = Set.of("A", "B", "C", "REJECTED", "NOT_GRADED");

    private final JdbcTemplate jdbc;
    private final ReferenceGenerator references;
    private final AuditService audit;
    private final ObjectMapper json;

    public InspectionDeskService(JdbcTemplate jdbc, ReferenceGenerator references, AuditService audit, ObjectMapper json) {
        this.jdbc = jdbc;
        this.references = references;
        this.audit = audit;
        this.json = json;
    }

    private static final String INSPECTIONS = """
            SELECT q.id, q.inspection_no, q.status, q.grade_assigned, q.inspected_at, q.created_at, q.updated_at,
                   u.full_name AS inspector, o.order_no, o.id AS order_id, q.batch_no, q.output_id,
                   q.defects::text AS details, q.isolated_volume_m3
              FROM sawmill.quality_inspections q
              LEFT JOIN auth.users u ON u.id = q.inspector_id
              LEFT JOIN sawmill.processing_orders o ON o.id = q.processing_order_id
            """;

    @Transactional(readOnly = true)
    public InspectionDesk.View view() {
        List<InspectionDesk.Record> records = jdbc.query(INSPECTIONS + " ORDER BY q.id DESC", (rs, i) -> record(rs));
        List<InspectionDesk.Batch> batches = jdbc.query("""
                SELECT p.id, p.batch_no, o.order_no FROM sawmill.production_outputs p
                  LEFT JOIN sawmill.processing_orders o ON o.id = p.order_id
                 WHERE p.status = 'POSTED' ORDER BY p.id DESC
                """, (rs, i) -> new InspectionDesk.Batch(rs.getString("batch_no"), rs.getString("order_no"),
                        batchTimber(rs.getLong("id"), rs.getString("batch_no"))));
        List<String> inspectors = jdbc.queryForList(
                "SELECT full_name FROM auth.users WHERE status = 'ACTIVE' AND customer_id IS NULL ORDER BY full_name",
                String.class);
        List<String> species = jdbc.queryForList("SELECT common_name FROM admin.species ORDER BY common_name",
                String.class);
        List<String> locations = jdbc.queryForList("SELECT name FROM inventory.locations WHERE active ORDER BY name",
                String.class);
        List<String> me = jdbc.queryForList("SELECT full_name FROM auth.users WHERE id = ?", String.class,
                CurrentUser.idOrNull());
        return new InspectionDesk.View(records, batches, inspectors, species, locations,
                me.isEmpty() ? "" : me.get(0), CompanyClock.today());
    }

    @Transactional
    public InspectionDesk.Record save(InspectionDesk.Save in) {
        String intent = in.intent();
        if (intent == null || !Set.of("DRAFT", "PASSED", "REJECTED").contains(intent)) {
            throw invalid("Unknown action.");
        }
        String grade = in.grade() == null ? "NOT_GRADED" : in.grade();
        if (!GRADES.contains(grade)) {
            throw invalid("Unknown grade.");
        }
        if (!intent.equals("DRAFT")) {
            if (grade.equals("NOT_GRADED") || in.inspectionDate() == null || blank(in.inspector())) {
                throw invalid("Choose the grade, inspector and date before submitting.");
            }
            if (intent.equals("REJECTED") != grade.equals("REJECTED")) {
                throw invalid("A rejected result needs the grade Rejected.");
            }
        }
        if (in.inspectionDate() != null && in.inspectionDate().isAfter(CompanyClock.today())) {
            throw invalid("The inspection date cannot be in the future.");
        }
        List<long[]> output = jdbc.query(
                "SELECT id, order_id FROM sawmill.production_outputs WHERE batch_no = ? AND status = 'POSTED'",
                (rs, i) -> new long[] {rs.getLong("id"), rs.getLong("order_id")}, in.batchNo());
        if (output.isEmpty()) {
            throw invalid("Choose a saved production batch.");
        }
        long outputId = output.get(0)[0];
        Long orderId = output.get(0)[1] == 0 ? null : output.get(0)[1];
        Long inspector = null;
        if (!blank(in.inspector())) {
            List<Long> found = jdbc.queryForList("SELECT id FROM auth.users WHERE full_name = ? ORDER BY id",
                    Long.class, in.inspector());
            if (found.isEmpty()) {
                throw invalid("Unknown inspector.");
            }
            inspector = found.get(0);
        }

        // One inspection per batch: a queued (pending) row is completed, never duplicated.
        List<String[]> existing = jdbc.query("""
                SELECT inspection_no, status FROM sawmill.quality_inspections WHERE output_id = ? ORDER BY id FOR UPDATE
                """, (rs, i) -> new String[] {rs.getString("inspection_no"), rs.getString("status")}, outputId);
        String number;
        Long user = CurrentUser.idOrNull();
        if (existing.isEmpty()) {
            number = references.next("QI");
            jdbc.update("""
                    INSERT INTO sawmill.quality_inspections (inspection_no, output_id, processing_order_id, batch_no,
                           status, created_by, updated_by) VALUES (?, ?, ?, ?, 'PENDING', ?, ?)
                    """, number, outputId, orderId, in.batchNo(), user, user);
        } else {
            number = existing.get(0)[0];
            if (in.inspectionNo() == null && !existing.get(0)[1].equals("PENDING")) {
                throw new ApiException(PlatformErrorCode.DATA_CONFLICT, "This batch already has inspection " + number + ".");
            }
            if (intent.equals("DRAFT") && Set.of("PASSED", "REJECTED").contains(existing.get(0)[1])) {
                throw new ApiException(PlatformErrorCode.INVALID_STATUS, "A submitted inspection cannot become a draft.");
            }
        }

        ObjectNode details = json.createObjectNode();
        details.set("timber", json.valueToTree(in.timber()));
        details.set("assessment", in.assessment());
        details.set("defect", in.defect());
        BigDecimal isolated = intent.equals("REJECTED") ? in.isolatedM3() : null;
        jdbc.update("""
                UPDATE sawmill.quality_inspections
                   SET status = ?, grade_assigned = ?, result = ?, inspected_at = ?, inspector_id = ?, defects = ?::jsonb,
                       isolated_volume_m3 = ?, submitted_at = CASE WHEN ? = 'DRAFT' THEN NULL ELSE now() END,
                       version = version + 1, updated_at = now(), updated_by = ?
                 WHERE inspection_no = ?
                """, intent, grade, intent.equals("DRAFT") ? null : intent,
                in.inspectionDate() == null ? null : Date.valueOf(in.inspectionDate()), inspector, write(details),
                isolated, intent, user, number);
        long id = jdbc.queryForObject("SELECT id FROM sawmill.quality_inspections WHERE inspection_no = ?", Long.class,
                number);
        evidence(id, in.evidenceFileIds() == null ? List.of() : in.evidenceFileIds());
        audit.record(intent.equals("DRAFT") ? "UPDATE" : "SUBMIT", "sawmill.quality_inspections", id, null, intent);
        return jdbc.queryForObject(INSPECTIONS + " WHERE q.id = ?", (rs, i) -> record(rs), id);
    }

    private void evidence(long inspectionId, List<Long> fileIds) {
        Long user = CurrentUser.idOrNull();
        List<Long> current = jdbc.queryForList(
                "SELECT file_id FROM sawmill.inspection_evidence WHERE inspection_id = ? AND NOT voided", Long.class,
                inspectionId);
        for (Long file : current) {
            if (!fileIds.contains(file)) {
                jdbc.update("""
                        UPDATE sawmill.inspection_evidence SET voided = true, version = version + 1, updated_at = now(),
                               updated_by = ? WHERE inspection_id = ? AND file_id = ?
                        """, user, inspectionId, file);
            }
        }
        for (Long file : fileIds) {
            if (!current.contains(file)) {
                if (jdbc.queryForObject("SELECT count(*) FROM admin.files WHERE id = ?", Integer.class, file) == 0) {
                    throw invalid("A photo was not uploaded. Add it again.");
                }
                jdbc.update("""
                        INSERT INTO sawmill.inspection_evidence (inspection_id, file_id, created_by, updated_by)
                        VALUES (?, ?, ?, ?)
                        """, inspectionId, file, user, user);
            }
        }
    }

    private InspectionDesk.Record record(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        long outputId = rs.getLong("output_id");
        String batchNo = rs.getString("batch_no");
        ObjectNode details = read(rs.getString("details"));
        InspectionDesk.Timber timber = details.hasNonNull("timber")
                ? json.convertValue(details.get("timber"), InspectionDesk.Timber.class)
                : batchTimber(outputId, batchNo);
        Timestamp inspected = rs.getTimestamp("inspected_at");
        List<InspectionDesk.Evidence> evidence = jdbc.query("""
                SELECT f.id, f.original_name, f.size_bytes, f.content_type FROM sawmill.inspection_evidence e
                  JOIN admin.files f ON f.id = e.file_id WHERE e.inspection_id = ? AND NOT e.voided ORDER BY e.id
                """, (r, i) -> new InspectionDesk.Evidence(r.getLong("id"), r.getString("original_name"),
                        r.getLong("size_bytes"), r.getString("content_type")), id);
        List<String[]> trace = jdbc.query("""
                SELECT COALESCE(t.tag_no, ft.record_no), fp.permit_no, lg.log_no
                  FROM sawmill.processing_inputs i
                  JOIN felling.logs lg ON lg.id = i.log_id
                  LEFT JOIN felling.felled_trees ft ON ft.id = lg.felled_tree_id
                  LEFT JOIN site.trees t ON t.id = ft.tree_id
                  LEFT JOIN felling.work_orders w ON w.id = ft.work_order_id
                  LEFT JOIN licence.felling_permits fp ON fp.id = w.permit_id
                 WHERE i.order_id = ? AND NOT i.voided ORDER BY lg.log_no LIMIT 1
                """, (r, i) -> new String[] {r.getString(1), r.getString(2), r.getString(3)}, rs.getLong("order_id"));
        String[] first = trace.isEmpty() ? new String[3] : trace.get(0);
        BigDecimal reserved = jdbc.queryForObject("""
                SELECT COALESCE(sum(s.reserved_m3), 0) FROM sawmill.production_output_lines p
                  JOIN inventory.stock_items s ON s.id = p.stock_item_id WHERE p.output_id = ?
                """, BigDecimal.class, outputId);
        List<InspectionDesk.Movement> movements = jdbc.query("""
                SELECT m.movement_no, m.reason, m.posted_at, u.full_name FROM inventory.stock_movements m
                  LEFT JOIN auth.users u ON u.id = m.posted_by
                 WHERE m.reference_type = 'PRODUCTION_OUTPUT' AND m.reference_id = ? ORDER BY m.id
                """, (r, i) -> new InspectionDesk.Movement(r.getString("movement_no"), r.getString("reason"),
                        instant(r.getTimestamp("posted_at")), r.getString("full_name")), outputId);
        return new InspectionDesk.Record(rs.getString("inspection_no"), rs.getString("status"),
                rs.getString("grade_assigned") == null ? "NOT_GRADED" : rs.getString("grade_assigned"),
                inspected == null ? rs.getTimestamp("created_at").toLocalDateTime().toLocalDate()
                        : inspected.toLocalDateTime().toLocalDate(),
                rs.getString("inspector"), rs.getString("order_no"), batchNo, timber, node(details, "assessment"),
                node(details, "defect"), evidence, new InspectionDesk.Trace(first[0], first[1], first[2]),
                new InspectionDesk.Stock(timber.volume(), reserved, rs.getBigDecimal("isolated_volume_m3")), movements,
                instant(rs.getTimestamp("updated_at")));
    }

    /** What the output lines say about a batch, before anyone has inspected it. */
    private InspectionDesk.Timber batchTimber(long outputId, String batchNo) {
        return jdbc.queryForObject("""
                SELECT string_agg(DISTINCT p.product, ', ') AS species, string_agg(DISTINCT p.size, ', ') AS sizes,
                       COALESCE(sum(p.pieces), 0) AS pieces, COALESCE(sum(p.volume_m3), 0) AS volume,
                       (SELECT l.name FROM sawmill.production_outputs o
                          JOIN sawmill.processing_orders po ON po.id = o.order_id
                          JOIN inventory.locations l ON l.id = po.location_id WHERE o.id = ?) AS location
                  FROM sawmill.production_output_lines p WHERE p.output_id = ? AND p.volume_m3 > 0
                """, (rs, i) -> new InspectionDesk.Timber(batchNo, rs.getString("species"), "Sawn timber",
                        rs.getString("sizes"), rs.getInt("pieces"), rs.getBigDecimal("volume"),
                        rs.getString("location")), outputId, outputId);
    }

    private static JsonNode node(ObjectNode details, String name) {
        return details.hasNonNull(name) ? details.get(name) : null;
    }

    private ObjectNode read(String value) {
        try {
            JsonNode tree = value == null ? null : json.readTree(value);
            return tree instanceof ObjectNode object ? object : json.createObjectNode();
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private String write(JsonNode node) {
        try {
            return json.writeValueAsString(node);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Instant instant(Timestamp value) {
        return value == null ? null : value.toInstant();
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static ApiException invalid(String message) {
        return new ApiException(PlatformErrorCode.VALIDATION_FAILED, message);
    }
}
