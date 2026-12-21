package lk.timbertrack.finance.fr48_accounting_export;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseProvider;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseType;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import lk.timbertrack.core.security.AppUserDetails;
import lk.timbertrack.core.security.AppUserDetailsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(type = DatabaseType.POSTGRES, provider = DatabaseProvider.ZONKY)
@ActiveProfiles("test")
class AccountingExportApiTest {

    private static final String BASE = "/api/v1/finance/accounting-export";

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    PasswordEncoder passwordEncoder;
    @Autowired
    AppUserDetailsService userDetails;
    @Autowired
    ObjectMapper json;

    AppUserDetails accountantMaker;
    AppUserDetails accountantChecker;
    AppUserDetails auditor;
    AppUserDetails compliance;

    @BeforeEach
    void setUp() {
        accountantMaker = createUserWithRole("fr48-acc-maker@test.local", "Nimali Accountant", "ACCOUNTANT");
        accountantChecker = createUserWithRole("fr48-acc-checker@test.local", "Kamal Approver", "ACCOUNTANT");
        auditor = createUserWithRole("fr48-auditor@test.local", "Ruwan Auditor", "AUDITOR");
        compliance = createUserWithRole("fr48-compliance@test.local", "Saman Compliance", "COMPLIANCE");

        // Keep FR-48 test cases isolated from one another while preserving the seeded default config row.
        jdbc.update("UPDATE finance.export_runs SET rerun_of = NULL");
        jdbc.update("DELETE FROM finance.export_runs");
        jdbc.update("DELETE FROM finance.account_mappings");
        jdbc.update("UPDATE finance.accounting_config SET active = true WHERE id = (SELECT MIN(id) FROM finance.accounting_config)");
    }

    private AppUserDetails createUserWithRole(String email, String fullName, String roleCode) {
        Long id = jdbc.queryForObject("""
                INSERT INTO auth.users (email, full_name, password_hash, status, mfa_required)
                VALUES (?, ?, ?, 'ACTIVE', false)
                ON CONFLICT (email) DO UPDATE SET full_name = EXCLUDED.full_name RETURNING id
                """, Long.class, email, fullName, passwordEncoder.encode("Password-2026"));
        jdbc.update("DELETE FROM auth.user_roles WHERE user_id = ?", id);
        jdbc.update(
            "INSERT INTO auth.user_roles (user_id, role_id) SELECT ?, id FROM auth.roles WHERE code = ? ON CONFLICT DO NOTHING",
            id, roleCode);
        return (AppUserDetails) userDetails.loadUserByUsername(email);
    }

    private Long seedCustomer(String suffix) {
        return jdbc.queryForObject(
            "INSERT INTO sales.customers (customer_code, name) VALUES (?, ?) RETURNING id",
            Long.class, "CUS-FR48-" + suffix, "FR48 Buyer " + suffix);
    }

    private JsonNode createMapping(AppUserDetails actor, String item, String code, String name) throws Exception {
        MvcResult res = mvc.perform(post(BASE + "/mappings")
                .with(user(actor)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                                {
                                  "systemItem": "%s",
                                  "accountCode": "%s",
                                  "accountName": "%s"
                                }
                                """.formatted(item, code, name)))
            .andExpect(status().isCreated())
            .andReturn();
        return json.readTree(res.getResponse().getContentAsString());
    }

    @Test
    void fullPostedDataExportSnapshotDownloadsOverlapBr07AndAuditLog() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Long customerId = seedCustomer(suffix);

        // Seed posted AND unposted source rows in 2025-01: only ISSUED invoices, CLEARED payments, and cost_entries export.
        jdbc.update("""
                INSERT INTO sales.invoices (invoice_no, customer_id, issue_date, subtotal, tax_total, total, status, void_reason)
                VALUES (?, ?, '2025-01-15', 100000.00, 18000.00, 118000.00, 'ISSUED', NULL),
                       (?, ?, '2025-01-16', 50000.00,  9000.00,  59000.00, 'DRAFT', NULL),
                       (?, ?, '2025-01-17', 25000.00,  4500.00,  29500.00, 'VOID', 'Duplicate test invoice voided')
                """, "INV-IS-" + suffix, customerId, "INV-DR-" + suffix, customerId, "INV-VD-" + suffix, customerId);

        jdbc.update("""
                INSERT INTO sales.payments (receipt_no, customer_id, paid_on, amount, method, reference, status)
                VALUES (?, ?, '2025-01-20', 80000.00, 'BANK_TRANSFER', ?, 'CLEARED'),
                       (?, ?, '2025-01-21', 30000.00, 'CHEQUE', ?, 'PENDING_CLEARANCE')
                """, "PAY-CL-" + suffix, customerId, "BT-" + suffix, "PAY-PD-" + suffix, customerId, "CHQ-" + suffix);

        long costSourceId = Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1_000_000L + 1000L;
        jdbc.update("""
                INSERT INTO finance.cost_entries (source_type, source_id, category, amount, cost_date)
                VALUES ('TRANSPORT', ?, 'Transport', 12500.00, '2025-01-22')
                """, costSourceId);

        // 1. Save connection settings & test connection
        mvc.perform(put(BASE + "/connection")
                .with(user(accountantMaker)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                                {
                                  "system": "QUICKBOOKS",
                                  "mode": "FILE_EXPORT",
                                  "scopes": ["invoices", "payments", "costJournals"],
                                  "periodStart": "2025-01-01",
                                  "periodEnd": "2025-01-31",
                                  "schedule": "MONTHLY_END"
                                }
                                """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.system").value("QUICKBOOKS"))
            .andExpect(jsonPath("$.mode").value("FILE_EXPORT"))
            .andExpect(jsonPath("$.schedule").value("MONTHLY_END"));

        mvc.perform(post(BASE + "/connection/test")
                .with(user(accountantMaker)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                                {
                                  "system": "QUICKBOOKS",
                                  "mode": "FILE_EXPORT",
                                  "scopes": ["invoices", "payments"],
                                  "periodStart": "2025-01-01",
                                  "periodEnd": "2025-01-31",
                                  "schedule": "MANUAL"
                                }
                                """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ok").value(true))
            .andExpect(jsonPath("$.messageKey").value("accountingExport.testResult.fileOk"));

        // 2. Zero active mappings guard blocks running export
        mvc.perform(post(BASE + "/runs")
                .with(user(accountantMaker)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                                {
                                  "system": "QUICKBOOKS",
                                  "mode": "FILE_EXPORT",
                                  "scopes": ["invoices"],
                                  "periodStart": "2025-01-01",
                                  "periodEnd": "2025-01-31"
                                }
                                """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        // 3. Create active account mappings
        JsonNode salesMap = createMapping(accountantMaker, "Timber Sales", "4010", "Sales Revenue");
        createMapping(accountantMaker, "VAT Output", "2100", "VAT Payable");
        createMapping(accountantMaker, "Customer Payments", "1100", "Bank Receipts");
        createMapping(accountantMaker, "Transport Cost", "5200", "Transport Expense");

        // 4. Execute routine non-overlapping export run with body idempotencyKey
        String idemKey = UUID.randomUUID().toString();
        String runPayload = """
                {
                  "system": "QUICKBOOKS",
                  "mode": "FILE_EXPORT",
                  "scopes": ["invoices", "payments", "costJournals"],
                  "periodStart": "2025-01-01",
                  "periodEnd": "2025-01-31",
                  "idempotencyKey": "%s"
                }
                """.formatted(idemKey);

        MvcResult runRes = mvc.perform(post(BASE + "/runs")
                .with(user(accountantMaker)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(runPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("SUCCESS"))
            .andExpect(jsonPath("$.approvalStatus").value("PENDING"))
            .andExpect(jsonPath("$.overlapFlag").value(false))
            .andExpect(jsonPath("$.recordCount").value(3))
            .andExpect(jsonPath("$.mappingSnapshot.length()").value(4))
            .andReturn();
        JsonNode firstRun = json.readTree(runRes.getResponse().getContentAsString());
        long firstRunId = firstRun.get("id").asLong();
        String firstRef = firstRun.get("reference").asText();

        // 5. Idempotency replay returns the exact same run; different payload with same key -> 422
        mvc.perform(post(BASE + "/runs")
                .with(user(accountantMaker)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(runPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(String.valueOf(firstRunId)))
            .andExpect(jsonPath("$.reference").value(firstRef));

        mvc.perform(post(BASE + "/runs")
                .with(user(accountantMaker)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                                {
                                  "system": "QUICKBOOKS",
                                  "mode": "FILE_EXPORT",
                                  "scopes": ["invoices"],
                                  "periodStart": "2025-02-01",
                                  "periodEnd": "2025-02-28",
                                  "idempotencyKey": "%s"
                                }
                                """.formatted(idemKey)))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));

        // 6. Routine non-overlapping run allows Accountant self-reconciliation
        mvc.perform(post(BASE + "/runs/{id}/approve", firstRunId)
                .with(user(accountantMaker)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"note\":\"Reconciled to trial balance\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.approvalStatus").value("APPROVED"))
            .andExpect(jsonPath("$.approvalNote").value("Reconciled to trial balance"));

        // 7. Deactivate 4010 (BR-09) and verify historic run CSV/JSON still keeps original snapshot (4010 present)
        long salesMapId = salesMap.get("id").asLong();
        mvc.perform(post(BASE + "/mappings/{id}/status-adjustment", salesMapId)
                .with(user(accountantMaker)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"Chart of accounts restructuring\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.active").value(false))
            .andExpect(jsonPath("$.adjustmentReason").value("Chart of accounts restructuring"));

        // Editing inactive mapping must fail with 409 INVALID_STATUS
        mvc.perform(put(BASE + "/mappings/{id}", salesMapId)
                .with(user(accountantMaker)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"systemItem\":\"Timber Sales\",\"accountCode\":\"4010\",\"accountName\":\"Blocked\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        MvcResult csvRes = mvc.perform(get(BASE + "/runs/{id}/download", firstRunId)
                .param("format", "csv")
                .with(user(auditor)))
            .andExpect(status().isOk())
            .andExpect(header().string("X-Content-Type-Options", "nosniff"))
            .andReturn();
        String csv = new String(csvRes.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
        assertThat(csv).startsWith("\uFEFFRunReference,PostingDate,");
        assertThat(csv).contains("4010").contains("100000.00").contains("18000.00").contains("80000.00").contains("12500.00");
        assertThat(csv).doesNotContain("50000.00").doesNotContain("25000.00").doesNotContain("30000.00");

        MvcResult jsonRes = mvc.perform(get(BASE + "/runs/{id}/download", firstRunId)
                .param("format", "json")
                .with(user(auditor)))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode exportedJson = json.readTree(jsonRes.getResponse().getContentAsString());
        assertThat(exportedJson.get("reference").asText()).isEqualTo(firstRef);
        assertThat(exportedJson.get("accountMappings").size()).isEqualTo(4);

        // 8. Overlapping export run triggers overlapFlag=true and strict BR-07 maker-checker
        MvcResult overlapRes = mvc.perform(post(BASE + "/run")
                .with(user(accountantMaker)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                                {
                                  "periodStart": "2025-01-10",
                                  "periodEnd": "2025-01-25",
                                  "scopes": ["invoices"],
                                  "overlapReason": "Adjusted VAT invoice"
                                }
                                """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"))
            .andExpect(jsonPath("$.overlapFlag").value(true))
            .andExpect(jsonPath("$.overlapRefs[0]").value(firstRef))
            .andReturn();
        long overlapRunId = json.readTree(overlapRes.getResponse().getContentAsString()).get("id").asLong();

        // Maker cannot self-approve flagged overlapping run -> 403 SELF_APPROVAL_NOT_ALLOWED
        mvc.perform(post(BASE + "/runs/{id}/approve", overlapRunId)
                .with(user(accountantMaker)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":0,\"note\":\"Self approve\"}"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("SELF_APPROVAL_NOT_ALLOWED"));

        // Second approver succeeds -> 200 APPROVED
        mvc.perform(post(BASE + "/runs/{id}/approve", overlapRunId)
                .with(user(accountantChecker)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":0,\"note\":\"Verified against ledger\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.approvalStatus").value("APPROVED"))
            .andExpect(jsonPath("$.workflowStatus").value("APPROVED"));

        // 9. Verify workspace GET and admin.audit_log entries
        mvc.perform(get(BASE).with(user(auditor)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.config.system").value("QUICKBOOKS"))
            .andExpect(jsonPath("$.mappings.length()").value(4))
            .andExpect(jsonPath("$.runs.length()").value(2));

        Integer auditRows = jdbc.queryForObject(
            "SELECT count(*) FROM admin.audit_log WHERE entity_type IN ('finance.accounting_config', 'finance.account_mappings', 'finance.export_runs')",
            Integer.class);
        assertThat(auditRows).isGreaterThanOrEqualTo(6);
    }

    @Test
    void failedRunRetryValidationConflictsRbacAndNoDelete() throws Exception {
        createMapping(accountantMaker, "Timber Sales", "4010", "Sales Revenue");
        Long configId = jdbc.queryForObject("SELECT MIN(id) FROM finance.accounting_config", Long.class);

        // Insert a FAILED run to test retry & download block
        Long failedId = jdbc.queryForObject("""
                INSERT INTO finance.export_runs
                    (config_id, reference, accounting_system, export_mode, scopes, period_start, period_end,
                     status, approval_status, error_message, created_by, updated_by)
                VALUES (?, 'ACC-2025-FAILED', 'XERO', 'API_SYNC', '["invoices"]', '2025-05-01', '2025-05-31',
                        'FAILED', 'PENDING', 'Xero API timeout (HTTP 504)', ?, ?)
                RETURNING id
                """, Long.class, configId, accountantMaker.getId(), accountantMaker.getId());

        // Download on FAILED run -> 409 INVALID_STATUS
        mvc.perform(get(BASE + "/runs/{id}/download", failedId).with(user(accountantMaker)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        // Retry FAILED run -> creates new SUCCESS run linked via rerun_of
        MvcResult retryRes = mvc.perform(post(BASE + "/runs/{id}/retry", failedId)
                .with(user(accountantMaker)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idempotencyKey\":\"" + UUID.randomUUID() + "\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("SUCCESS"))
            .andExpect(jsonPath("$.system").value("XERO"))
            .andExpect(jsonPath("$.mode").value("API_SYNC"))
            .andReturn();
        long retriedId = json.readTree(retryRes.getResponse().getContentAsString()).get("id").asLong();

        Long rerunOf = jdbc.queryForObject("SELECT rerun_of FROM finance.export_runs WHERE id = ?", Long.class, retriedId);
        assertThat(rerunOf).isEqualTo(failedId);

        // Retrying a non-FAILED run -> 409 INVALID_STATUS
        mvc.perform(post(BASE + "/runs/{id}/retry", retriedId)
                .with(user(accountantMaker)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        // Stale version on config update -> 409 VERSION_CONFLICT
        mvc.perform(put(BASE + "/config/{id}", configId)
                .with(user(accountantMaker)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"periodCloseDay\":10,\"version\":999}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));

        // Validation errors: blank body -> 400 VALIDATION_FAILED with fieldErrors; unknown ID -> 404
        mvc.perform(post(BASE + "/mappings")
                .with(user(accountantMaker)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
            .andExpect(jsonPath("$.fieldErrors").isNotEmpty());

        mvc.perform(get(BASE + "/runs/999999").with(user(auditor)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("NOT_FOUND"));

        // BR-09: DELETE endpoints do not exist -> 405 Method Not Allowed
        mvc.perform(delete(BASE + "/config/{id}", configId).with(user(accountantMaker)).with(csrf()))
            .andExpect(status().isMethodNotAllowed());
        mvc.perform(delete(BASE + "/runs/{id}", retriedId).with(user(accountantMaker)).with(csrf()))
            .andExpect(status().isMethodNotAllowed());

        // RBAC: unauthenticated -> 401; AUDITOR is read-only (403 on write/approve); COMPLIANCE has no access (403 on GET)
        mvc.perform(get(BASE))
            .andExpect(status().isUnauthorized());

        mvc.perform(get(BASE + "/runs").with(user(auditor)))
            .andExpect(status().isOk());

        mvc.perform(post(BASE + "/runs")
                .with(user(auditor)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"periodStart\":\"2025-06-01\",\"periodEnd\":\"2025-06-30\"}"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mvc.perform(post(BASE + "/runs/{id}/approve", retriedId)
                .with(user(auditor)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"note\":\"Blocked\"}"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mvc.perform(get(BASE).with(user(compliance)))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }
}
