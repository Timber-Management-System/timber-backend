package lk.timbertrack.inventory.fr33_traceability.service;

import lk.timbertrack.core.web.ApiPaths;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import lk.timbertrack.businessrules.br03_log_traceability.LogTraceabilityRule;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.inventory.fr33_traceability.api.dto.TraceabilitySearchResponse;
import lk.timbertrack.inventory.fr33_traceability.api.dto.TraceabilitySearchResponse.CustodyChain;
import lk.timbertrack.inventory.fr33_traceability.api.dto.TraceabilitySearchResponse.DispatchNode;
import lk.timbertrack.inventory.fr33_traceability.api.dto.TraceabilitySearchResponse.FelledTreeNode;
import lk.timbertrack.inventory.fr33_traceability.api.dto.TraceabilitySearchResponse.InvoiceNode;
import lk.timbertrack.inventory.fr33_traceability.api.dto.TraceabilitySearchResponse.LogNode;
import lk.timbertrack.inventory.fr33_traceability.api.dto.TraceabilitySearchResponse.OutputBatchNode;
import lk.timbertrack.inventory.fr33_traceability.api.dto.TraceabilitySearchResponse.PermitNode;
import lk.timbertrack.inventory.fr33_traceability.api.dto.TraceabilitySearchResponse.ProcessingOrderNode;
import lk.timbertrack.inventory.fr33_traceability.api.dto.TraceabilitySearchResponse.ReceiptNode;
import lk.timbertrack.inventory.fr33_traceability.api.dto.TraceabilitySearchResponse.StockItemNode;
import lk.timbertrack.inventory.fr33_traceability.api.dto.TraceabilitySearchResponse.TreeNode;
import lk.timbertrack.inventory.fr33_traceability.api.dto.TraceabilitySearchResponse.TripNode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-33 Traceability: searches by log number, batch, invoice or QR code and returns the full chain of custody.
 * Business rules: BR-03 (every log links back to a felled tree and its felling permit).
 */
@Service
public class TraceabilityService {

    private final JdbcTemplate jdbc;

    public TraceabilityService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * GET /api/v1/inventory/traceability/search
     * Accepts q, logNo, qrCode, batchNo, or invoiceNo and returns the chain of custody:
     * permit -> tree -> felled tree -> log -> trip -> receipt -> processing order -> output batch -> stock item -> dispatch -> invoice.
     */
    @Transactional(readOnly = true)
    public TraceabilitySearchResponse search(Map<String, String> params) {
        String term = resolveSearchTerm(params);
        if (term == null || term.isBlank()) {
            throw new ApiException(
                    PlatformErrorCode.VALIDATION_FAILED,
                    "Provide a search query (q, logNo, qrCode, batchNo, or invoiceNo)");
        }

        String normalized = term.trim();
        String likePattern = "%" + normalized.toLowerCase() + "%";

        String sql = """
                SELECT DISTINCT ON (l.id)
                       l.id                 AS log_id,
                       l.log_no             AS log_no,
                       l.qr_code            AS qr_code,
                       l.grade              AS log_grade,
                       l.length_m           AS log_length_m,
                       l.volume_m3          AS log_volume_m3,
                       l.status             AS log_status,

                       ft.id                AS felled_tree_id,
                       ft.felled_on         AS felled_on,
                       ft.total_volume_m3   AS felled_volume_m3,
                       ft.status            AS felled_status,

                       wo.id                AS work_order_id,
                       wo.wo_no             AS work_order_no,

                       COALESCE(ft.permit_id, wo.permit_id) AS permit_id,
                       fp.permit_no         AS permit_no,
                       fp.status            AS permit_status,
                       fp.valid_from        AS permit_valid_from,
                       fp.expires_on        AS permit_valid_until,
                       fp.issuing_officer   AS permit_issuing_officer,

                       st.id                AS tree_id,
                       st.tag_no            AS tag_no,
                       lot.id               AS lot_id,
                       lot.lot_no           AS lot_no,
                       site.id              AS site_id,
                       site.site_code       AS site_code,
                       site.name            AS site_name,
                       sp.common_name       AS species_name,
                       sp.scientific_name   AS scientific_name,
                       st.girth_cm          AS tree_girth_cm,
                       st.height_m          AS tree_height_m,
                       st.latitude          AS tree_latitude,
                       st.longitude         AS tree_longitude,
                       st.photo_file_id     AS tree_photo_file_id,
                       st.surveyed_on       AS tree_surveyed_on,

                       tr.id                AS trip_id,
                       tr.trip_no           AS trip_no,
                       veh.reg_no           AS vehicle_reg_no,
                       drv.full_name        AS driver_name,
                       tr.departed_at       AS trip_departed_at,
                       tr.arrived_at        AS trip_arrived_at,
                       tr.status            AS trip_status,
                       tp.permit_no         AS transport_permit_no,

                       lr.id                AS receipt_id,
                       lr.receipt_no        AS receipt_no,
                       lr.yard_location_id  AS yard_location_id,
                       loc.name             AS yard_location_name,
                       lr.received_at       AS receipt_received_at,
                       lr.total_m3          AS receipt_total_m3,
                       lr.status            AS receipt_status,

                       po.id                AS order_id,
                       po.order_no          AS order_no,
                       po.planned_date      AS order_planned_date,
                       po.target_output_m3  AS order_target_output_m3,
                       po.status            AS order_status,

                       outp.id              AS output_id,
                       outp.output_no       AS output_no,
                       outp.batch_no        AS output_batch_no,
                       outp.produced_on     AS output_produced_on,
                       outp.total_m3        AS output_total_m3,
                       outp.status          AS output_status,

                       si.id                AS stock_item_id,
                       si.item_code         AS stock_item_code,
                       si.batch_no          AS stock_batch_no,
                       si.grade             AS stock_grade,
                       si.on_hand_m3        AS stock_on_hand_m3,
                       si.status            AS stock_status,

                       disp.id              AS dispatch_id,
                       disp.dispatch_no     AS dispatch_no,
                       so.id                AS sales_order_id,
                       so.order_no          AS sales_order_no,
                       disp.dispatch_date   AS dispatch_date,
                       disp.status          AS dispatch_status,

                       inv.id               AS invoice_id,
                       inv.invoice_no       AS invoice_no,
                       inv.issue_date       AS invoice_issue_date,
                       inv.total            AS invoice_total,
                       inv.status           AS invoice_status

                  FROM felling.logs l
                  LEFT JOIN felling.felled_trees ft           ON ft.id = l.felled_tree_id
                  LEFT JOIN felling.work_orders wo            ON wo.id = ft.work_order_id
                  LEFT JOIN licence.felling_permits fp        ON fp.id = COALESCE(ft.permit_id, wo.permit_id)
                  LEFT JOIN site.trees st                     ON st.id = ft.tree_id
                  LEFT JOIN site.lots lot                     ON lot.id = COALESCE(ft.lot_id, st.lot_id)
                  LEFT JOIN site.sites site                   ON site.id = COALESCE(lot.site_id, wo.site_id)
                  LEFT JOIN admin.species sp                  ON sp.id = COALESCE(l.species_id, ft.species_id, st.species_id)
                  LEFT JOIN transport.trip_logs tl            ON tl.log_id = l.id
                  LEFT JOIN transport.trips tr                ON tr.id = tl.trip_id
                  LEFT JOIN licence.transport_permits tp      ON tp.id = tr.transport_permit_id
                  LEFT JOIN transport.vehicles veh            ON veh.id = tr.vehicle_id
                  LEFT JOIN transport.drivers drv             ON drv.id = tr.driver_id
                  LEFT JOIN sawmill.log_receipt_lines lrl     ON lrl.log_id = l.id
                  LEFT JOIN sawmill.log_receipts lr           ON lr.id = lrl.receipt_id
                  LEFT JOIN inventory.locations loc           ON loc.id = lr.yard_location_id
                  LEFT JOIN sawmill.processing_inputs pi      ON pi.log_id = l.id
                  LEFT JOIN sawmill.processing_orders po      ON po.id = pi.order_id
                  LEFT JOIN sawmill.production_outputs outp   ON outp.order_id = po.id
                  LEFT JOIN sawmill.production_output_lines pol ON pol.output_id = outp.id
                  LEFT JOIN inventory.stock_items si          ON si.id = pol.stock_item_id OR si.log_id = l.id
                  LEFT JOIN sales.dispatch_lines dl           ON dl.stock_item_id = si.id
                  LEFT JOIN sales.dispatches disp             ON disp.id = dl.dispatch_id
                  LEFT JOIN sales.sales_orders so             ON so.id = COALESCE(disp.order_id, po.sales_order_id)
                  LEFT JOIN sales.invoices inv                ON inv.dispatch_id = disp.id OR inv.order_id = so.id
                 WHERE lower(l.log_no) LIKE ?
                    OR lower(COALESCE(l.qr_code, '')) LIKE ?
                    OR lower(COALESCE(outp.batch_no, '')) LIKE ?
                    OR lower(COALESCE(si.batch_no, '')) LIKE ?
                    OR lower(COALESCE(inv.invoice_no, '')) LIKE ?
                    OR lower(COALESCE(fp.permit_no, '')) LIKE ?
                    OR lower(COALESCE(st.tag_no, '')) LIKE ?
                 ORDER BY l.id DESC, inv.id DESC NULLS LAST, disp.id DESC NULLS LAST, outp.id DESC NULLS LAST
                 LIMIT 50
                """;

        List<CustodyChain> results = jdbc.query(
                sql,
                (rs, rowNum) -> mapChain(rs),
                likePattern,
                likePattern,
                likePattern,
                likePattern,
                likePattern,
                likePattern,
                likePattern);

        return new TraceabilitySearchResponse(normalized, results.size(), results);
    }

    private CustodyChain mapChain(ResultSet rs) throws SQLException {
        Long felledTreeId = rs.getObject("felled_tree_id", Long.class);
        Long permitId = rs.getObject("permit_id", Long.class);

        // BR-03: every log must link back to a felled tree and its felling permit. A broken chain is still shown
        // (an auditor needs to see it), marked br03Compliant = false, so one bad log never hides the other matches.
        boolean br03Compliant = true;
        try {
            LogTraceabilityRule.check(felledTreeId, permitId);
        } catch (BusinessRuleViolation e) {
            br03Compliant = false;
        }

        PermitNode permit = new PermitNode(
                permitId,
                rs.getString("permit_no"),
                rs.getString("permit_status"),
                toLocalDate(rs.getDate("permit_valid_from")),
                toLocalDate(rs.getDate("permit_valid_until")),
                rs.getString("permit_issuing_officer"));

        Long treeId = rs.getObject("tree_id", Long.class);
        TreeNode tree = treeId == null ? null : new TreeNode(
                treeId,
                rs.getString("tag_no"),
                rs.getObject("lot_id", Long.class),
                rs.getString("lot_no"),
                rs.getObject("site_id", Long.class),
                rs.getString("site_code"),
                rs.getString("site_name"),
                rs.getString("species_name"),
                rs.getString("scientific_name"),
                rs.getBigDecimal("tree_girth_cm"),
                rs.getBigDecimal("tree_height_m"),
                rs.getBigDecimal("tree_latitude"),
                rs.getBigDecimal("tree_longitude"),
                toLocalDate(rs.getDate("tree_surveyed_on")),
                treePhotoUrl(rs));

        FelledTreeNode felledTree = new FelledTreeNode(
                felledTreeId,
                rs.getObject("work_order_id", Long.class),
                rs.getString("work_order_no"),
                toLocalDate(rs.getDate("felled_on")),
                rs.getBigDecimal("felled_volume_m3"),
                rs.getString("felled_status"));

        LogNode log = new LogNode(
                rs.getLong("log_id"),
                rs.getString("log_no"),
                rs.getString("qr_code"),
                rs.getString("log_grade"),
                rs.getBigDecimal("log_length_m"),
                rs.getBigDecimal("log_volume_m3"),
                rs.getString("log_status"));

        Long tripId = rs.getObject("trip_id", Long.class);
        TripNode trip = tripId == null ? null : new TripNode(
                tripId,
                rs.getString("trip_no"),
                rs.getString("vehicle_reg_no"),
                rs.getString("driver_name"),
                toInstant(rs.getTimestamp("trip_departed_at")),
                toInstant(rs.getTimestamp("trip_arrived_at")),
                rs.getString("trip_status"),
                rs.getString("transport_permit_no"));

        Long receiptId = rs.getObject("receipt_id", Long.class);
        ReceiptNode receipt = receiptId == null ? null : new ReceiptNode(
                receiptId,
                rs.getString("receipt_no"),
                rs.getObject("yard_location_id", Long.class),
                rs.getString("yard_location_name"),
                toInstant(rs.getTimestamp("receipt_received_at")),
                rs.getBigDecimal("receipt_total_m3"),
                rs.getString("receipt_status"));

        Long orderId = rs.getObject("order_id", Long.class);
        ProcessingOrderNode processingOrder = orderId == null ? null : new ProcessingOrderNode(
                orderId,
                rs.getString("order_no"),
                toLocalDate(rs.getDate("order_planned_date")),
                rs.getBigDecimal("order_target_output_m3"),
                rs.getString("order_status"));

        Long outputId = rs.getObject("output_id", Long.class);
        OutputBatchNode outputBatch = outputId == null ? null : new OutputBatchNode(
                outputId,
                rs.getString("output_no"),
                rs.getString("output_batch_no"),
                toLocalDate(rs.getDate("output_produced_on")),
                rs.getBigDecimal("output_total_m3"),
                rs.getString("output_status"));

        Long stockItemId = rs.getObject("stock_item_id", Long.class);
        StockItemNode stockItem = stockItemId == null ? null : new StockItemNode(
                stockItemId,
                rs.getString("stock_item_code"),
                rs.getString("stock_batch_no"),
                rs.getString("stock_grade"),
                rs.getBigDecimal("stock_on_hand_m3"),
                rs.getString("stock_status"));

        Long dispatchId = rs.getObject("dispatch_id", Long.class);
        DispatchNode dispatch = dispatchId == null ? null : new DispatchNode(
                dispatchId,
                rs.getString("dispatch_no"),
                rs.getObject("sales_order_id", Long.class),
                rs.getString("sales_order_no"),
                toLocalDate(rs.getDate("dispatch_date")),
                rs.getString("dispatch_status"));

        Long invoiceId = rs.getObject("invoice_id", Long.class);
        InvoiceNode invoice = invoiceId == null ? null : new InvoiceNode(
                invoiceId,
                rs.getString("invoice_no"),
                toLocalDate(rs.getDate("invoice_issue_date")),
                rs.getBigDecimal("invoice_total"),
                rs.getString("invoice_status"));

        return new CustodyChain(
                br03Compliant,
                permit,
                tree,
                felledTree,
                log,
                trip,
                receipt,
                processingOrder,
                outputBatch,
                stockItem,
                dispatch,
                invoice);
    }

    private static String resolveSearchTerm(Map<String, String> params) {
        if (params == null || params.isEmpty()) {
            return null;
        }
        List<String> keys = new ArrayList<>(List.of("q", "logNo", "qrCode", "batchNo", "invoiceNo"));
        for (String key : keys) {
            String value = params.get(key);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private static LocalDate toLocalDate(Date sqlDate) {
        return sqlDate != null ? sqlDate.toLocalDate() : null;
    }

    private static Instant toInstant(Timestamp sqlTimestamp) {
        return sqlTimestamp != null ? sqlTimestamp.toInstant() : null;
    }

    /** Where the survey photo is served (FR-11); null when no file was uploaded, so the page shows the GPS card. */
    private static String treePhotoUrl(ResultSet rs) throws SQLException {
        Long fileId = rs.getObject("tree_photo_file_id", Long.class);
        return fileId == null ? null : ApiPaths.V1 + "/site-tree/trees/" + rs.getLong("tree_id") + "/photo";
    }
}
