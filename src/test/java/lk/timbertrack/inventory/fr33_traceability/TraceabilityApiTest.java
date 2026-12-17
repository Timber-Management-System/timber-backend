package lk.timbertrack.inventory.fr33_traceability;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import java.util.UUID;
import lk.timbertrack.core.security.AppUserDetails;
import lk.timbertrack.core.security.AppUserDetailsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(type = AutoConfigureEmbeddedDatabase.DatabaseType.POSTGRES, provider = AutoConfigureEmbeddedDatabase.DatabaseProvider.ZONKY)
@ActiveProfiles("test")
class TraceabilityApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    AppUserDetailsService userDetails;

    AppUserDetails auditor;

    @BeforeEach
    void setUpUser() {
        String email = "fr33-auditor@test.local";
        Long id = jdbc.queryForObject("""
                INSERT INTO auth.users (email, full_name, password_hash, status, mfa_required)
                VALUES (?, 'FR33 Auditor', ?, 'ACTIVE', false)
                ON CONFLICT (email) DO UPDATE SET full_name = EXCLUDED.full_name RETURNING id
                """, Long.class, email, passwordEncoder.encode("Password-2026"));
        jdbc.update("DELETE FROM auth.user_roles WHERE user_id = ?", id);
        jdbc.update(
                "INSERT INTO auth.user_roles (user_id, role_id) SELECT ?, id FROM auth.roles WHERE code = 'AUDITOR' ON CONFLICT DO NOTHING",
                id);
        auditor = (AppUserDetails) userDetails.loadUserByUsername(email);
    }

    @Test
    void fullChainOfCustodySearchAndBr03Validation() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        Long speciesId = jdbc.queryForObject(
                "INSERT INTO admin.species (code, common_name) VALUES (?, ?) RETURNING id",
                Long.class,
                "SP-" + suffix,
                "Teak " + suffix);

        Long licenceId = jdbc.queryForObject("""
                INSERT INTO licence.company_licences (licence_no, status)
                VALUES (?, 'ACTIVE') RETURNING id
                """, Long.class, "LIC-" + suffix);

        Long siteId = jdbc.queryForObject(
                "INSERT INTO site.sites (site_code, name) VALUES (?, ?) RETURNING id",
                Long.class,
                "ST-" + suffix,
                "Forest Site " + suffix);

        Long lotId = jdbc.queryForObject(
                "INSERT INTO site.lots (site_id, lot_no) VALUES (?, ?) RETURNING id",
                Long.class,
                siteId,
                "LOT-" + suffix);

        Long treeId = jdbc.queryForObject(
                "INSERT INTO site.trees (lot_id, tag_no, species_id) VALUES (?, ?, ?) RETURNING id",
                Long.class,
                lotId,
                "TR-" + suffix,
                speciesId);

        Long permitId = jdbc.queryForObject("""
                INSERT INTO licence.felling_permits (permit_no, licence_id, site_id, valid_from, expires_on, status)
                VALUES (?, ?, ?, '2026-01-01', '2030-12-31', 'ACTIVE') RETURNING id
                """, Long.class, "FP-" + suffix, licenceId, siteId);

        Long workOrderId = jdbc.queryForObject("""
                INSERT INTO felling.work_orders (wo_no, permit_id, site_id, status)
                VALUES (?, ?, ?, 'COMPLETED') RETURNING id
                """, Long.class, "WO-" + suffix, permitId, siteId);

        Long felledTreeId = jdbc.queryForObject(
                """
                        INSERT INTO felling.felled_trees (work_order_id, permit_id, lot_id, tree_id, species_id, felled_on, total_volume_m3, status)
                        VALUES (?, ?, ?, ?, ?, '2026-12-10', 2.450, 'LOGGED') RETURNING id
                        """,
                Long.class, workOrderId, permitId, lotId, treeId, speciesId);

        String logNo = "LOG-" + suffix;
        String qrCode = "QR-" + suffix;
        Long logId = jdbc.queryForObject(
                """
                        INSERT INTO felling.logs (log_no, felled_tree_id, species_id, length_m, volume_m3, grade, qr_code, status)
                        VALUES (?, ?, ?, 4.20, 1.250, 'A', ?, 'PROCESSED') RETURNING id
                        """,
                Long.class, logNo, felledTreeId, speciesId, qrCode);

        Long tripId = jdbc.queryForObject("""
                INSERT INTO transport.trips (trip_no, origin_site_id, loaded_m3, status)
                VALUES (?, ?, 1.250, 'DELIVERED') RETURNING id
                """, Long.class, "TRP-" + suffix, siteId);
        jdbc.update("INSERT INTO transport.trip_logs (trip_id, log_id, volume_m3, received) VALUES (?, ?, 1.250, true)",
                tripId, logId);

        Long locationId = jdbc.queryForObject(
                "INSERT INTO inventory.locations (code, name, type, active) VALUES (?, ?, 'YARD', true) RETURNING id",
                Long.class,
                "YRD-" + suffix,
                "Sawmill Yard " + suffix);

        Long receiptId = jdbc.queryForObject("""
                INSERT INTO sawmill.log_receipts (receipt_no, trip_id, yard_location_id, total_logs, total_m3, status)
                VALUES (?, ?, ?, 1, 1.250, 'COMPLETED') RETURNING id
                """, Long.class, "RCP-" + suffix, tripId, locationId);
        jdbc.update(
                "INSERT INTO sawmill.log_receipt_lines (receipt_id, log_id, volume_m3, grade) VALUES (?, ?, 1.250, 'A')",
                receiptId, logId);

        Long customerId = jdbc.queryForObject(
                "INSERT INTO sales.customers (customer_code, name) VALUES (?, ?) RETURNING id",
                Long.class,
                "CUS-" + suffix,
                "Customer " + suffix);

        Long salesOrderId = jdbc.queryForObject("""
                INSERT INTO sales.sales_orders (order_no, customer_id, order_date, status)
                VALUES (?, ?, '2026-12-12', 'DISPATCHED') RETURNING id
                """, Long.class, "SO-" + suffix, customerId);

        Long procOrderId = jdbc.queryForObject(
                """
                        INSERT INTO sawmill.processing_orders (order_no, species_id, sales_order_id, planned_date, target_output_m3, status)
                        VALUES (?, ?, ?, '2026-12-11', 1.000, 'COMPLETED') RETURNING id
                        """,
                Long.class, "PO-" + suffix, speciesId, salesOrderId);
        jdbc.update("INSERT INTO sawmill.processing_inputs (order_id, log_id, volume_m3) VALUES (?, ?, 1.250)",
                procOrderId, logId);

        String batchNo = "BAT-" + suffix;
        Long outputId = jdbc.queryForObject("""
                INSERT INTO sawmill.production_outputs (output_no, order_id, batch_no, produced_on, total_m3, status)
                VALUES (?, ?, ?, '2026-12-11', 0.950, 'POSTED') RETURNING id
                """, Long.class, "OUT-" + suffix, procOrderId, batchNo);

        Long stockItemId = jdbc.queryForObject(
                """
                        INSERT INTO inventory.stock_items (item_code, item_type, species_id, grade, location_id, batch_no, log_id, on_hand_m3, status)
                        VALUES (?, 'SAWN_TIMBER', ?, 'A', ?, ?, ?, 0.950, 'AVAILABLE') RETURNING id
                        """,
                Long.class, "STK-" + suffix, speciesId, locationId, batchNo, logId);
        jdbc.update(
                "INSERT INTO sawmill.production_output_lines (output_id, product, grade, volume_m3, stock_item_id) VALUES (?, 'PLANKS', 'A', 0.950, ?)",
                outputId, stockItemId);

        Long dispatchId = jdbc.queryForObject("""
                INSERT INTO sales.dispatches (dispatch_no, order_id, dispatch_date, status)
                VALUES (?, ?, '2026-12-13', 'DELIVERED') RETURNING id
                """, Long.class, "DSP-" + suffix, salesOrderId);
        jdbc.update("INSERT INTO sales.dispatch_lines (dispatch_id, stock_item_id, quantity_m3) VALUES (?, ?, 0.950)",
                dispatchId, stockItemId);

        String invoiceNo = "INV-" + suffix;
        jdbc.update("""
                INSERT INTO sales.invoices (invoice_no, customer_id, order_id, dispatch_id, issue_date, total, status)
                VALUES (?, ?, ?, ?, '2026-12-14', 125000.00, 'ISSUED')
                """, invoiceNo, customerId, salesOrderId, dispatchId);

        // 1. Unauthenticated -> 401
        mvc.perform(get("/api/v1/inventory/traceability/search").param("q", logNo))
                .andExpect(status().isUnauthorized());

        // 2. Missing search query -> 400 VALIDATION_FAILED
        mvc.perform(get("/api/v1/inventory/traceability/search").with(user(auditor)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        // 3. Search by logNo returns complete chain of custody
        mvc.perform(get("/api/v1/inventory/traceability/search").param("q", logNo).with(user(auditor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matchCount").value(1))
                .andExpect(jsonPath("$.results[0].br03Compliant").value(true))
                .andExpect(jsonPath("$.results[0].permit.permitNo").value("FP-" + suffix))
                .andExpect(jsonPath("$.results[0].tree.treeNo").value("TR-" + suffix))
                .andExpect(jsonPath("$.results[0].log.logNo").value(logNo))
                .andExpect(jsonPath("$.results[0].trip.tripNo").value("TRP-" + suffix))
                .andExpect(jsonPath("$.results[0].receipt.receiptNo").value("RCP-" + suffix))
                .andExpect(jsonPath("$.results[0].processingOrder.orderNo").value("PO-" + suffix))
                .andExpect(jsonPath("$.results[0].outputBatch.batchNo").value(batchNo))
                .andExpect(jsonPath("$.results[0].stockItem.itemCode").value("STK-" + suffix))
                .andExpect(jsonPath("$.results[0].dispatch.dispatchNo").value("DSP-" + suffix))
                .andExpect(jsonPath("$.results[0].invoice.invoiceNo").value(invoiceNo));

        // 4. Search by QR code, batchNo, and invoiceNo also resolves the same chain
        mvc.perform(get("/api/v1/inventory/traceability/search").param("qrCode", qrCode).with(user(auditor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].log.logNo").value(logNo));

        mvc.perform(get("/api/v1/inventory/traceability/search").param("batchNo", batchNo).with(user(auditor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].log.logNo").value(logNo));

        mvc.perform(get("/api/v1/inventory/traceability/search").param("invoiceNo", invoiceNo).with(user(auditor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].log.logNo").value(logNo));

        // 5. BR-03 broken traceability link (work order without permit): still found, so an auditor can see it,
        // but marked br03Compliant = false
        Long unpermittedWoId = jdbc.queryForObject("""
                INSERT INTO felling.work_orders (wo_no, site_id, status)
                VALUES (?, ?, 'COMPLETED') RETURNING id
                """, Long.class, "WO-NOP-" + suffix, siteId);
        Long unpermittedFelledId = jdbc.queryForObject("""
                INSERT INTO felling.felled_trees (work_order_id, species_id, felled_on, total_volume_m3, status)
                VALUES (?, ?, '2026-12-10', 1.000, 'LOGGED') RETURNING id
                """, Long.class, unpermittedWoId, speciesId);
        String orphanLogNo = "LOG-NOP-" + suffix;
        jdbc.update("""
                INSERT INTO felling.logs (log_no, felled_tree_id, species_id, volume_m3, status)
                VALUES (?, ?, ?, 1.000, 'ACTIVE')
                """, orphanLogNo, unpermittedFelledId, speciesId);

        mvc.perform(get("/api/v1/inventory/traceability/search").param("q", orphanLogNo).with(user(auditor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].log.logNo").value(orphanLogNo))
                .andExpect(jsonPath("$.results[0].br03Compliant").value(false))
                .andExpect(jsonPath("$.results[0].permit.permitNo").doesNotExist());

        // 6. The permit number finds its logs too (the PERMIT search on the traceability page)
        mvc.perform(get("/api/v1/inventory/traceability/search").param("q", "FP-" + suffix).with(user(auditor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].log.logNo").value(logNo))
                .andExpect(jsonPath("$.results[0].permit.permitNo").value("FP-" + suffix));
    }
}
