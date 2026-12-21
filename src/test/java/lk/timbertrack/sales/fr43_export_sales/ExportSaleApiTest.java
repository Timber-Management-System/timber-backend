package lk.timbertrack.sales.fr43_export_sales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseProvider;
import io.zonky.test.db.AutoConfigureEmbeddedDatabase.DatabaseType;
import java.time.LocalDate;
import java.util.UUID;
import lk.timbertrack.businessrules.br12_export_documents.ExportDocumentsRule;
import lk.timbertrack.core.security.AppUserDetails;
import lk.timbertrack.core.security.AppUserDetailsService;
import lk.timbertrack.core.time.CompanyClock;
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
class ExportSaleApiTest {

    private static final String BASE = "/api/v1/sales/export-sales/records";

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

    private AppUserDetails userWithRole(String email, String roleCode) {
        Long id = jdbc.queryForObject("""
                INSERT INTO auth.users (email, full_name, password_hash, status, mfa_required)
                VALUES (?, 'FR-43 Test User', ?, 'ACTIVE', false)
                ON CONFLICT (email) DO UPDATE SET full_name = EXCLUDED.full_name RETURNING id
                """, Long.class, email, passwordEncoder.encode("Password-2026"));
        jdbc.update("INSERT INTO auth.user_roles (user_id, role_id) SELECT ?, id FROM auth.roles WHERE code = ? "
            + "ON CONFLICT DO NOTHING", id, roleCode);
        return (AppUserDetails) userDetails.loadUserByUsername(email);
    }

    private Long createCustomer() {
        String key = UUID.randomUUID().toString().substring(0, 8);
        return jdbc.queryForObject(
            "INSERT INTO sales.customers (customer_code, name) VALUES (?, ?) RETURNING id",
            Long.class, "CUST-" + key, "Export Buyer " + key);
    }

    private JsonNode createDraft(AppUserDetails sales, Long customerId, LocalDate etd) throws Exception {
        String etdField = etd == null ? "" : "\"etd\":\"" + etd + "\",";
        String body = """
                {
                  "customerId": %d,
                  "destination": "Germany",
                  "incoterm": "FOB Colombo",
                  "currency": "eur",
                  "totalValue": 48500.00,
                  %s
                  "containerNo": "MSCU-1234567"
                }
                """.formatted(customerId, etdField);

        MvcResult res = mvc.perform(post(BASE)
                .with(user(sales)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("DRAFT"))
            .andExpect(jsonPath("$.docStatus").value("MISSING"))
            .andExpect(jsonPath("$.currency").value("EUR"))
            .andReturn();
        return json.readTree(res.getResponse().getContentAsString());
    }

    private void addAllRequiredDocs(AppUserDetails sales, Long exportSaleId, String verification) throws Exception {
        for (String docType : ExportDocumentsRule.REQUIRED) {
            mvc.perform(post(BASE + "/{id}/documents", exportSaleId)
                    .with(user(sales)).with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                                    {
                                      "docType": "%s",
                                      "docNo": "DOC-%s",
                                      "issuer": "Export Authority",
                                      "required": true,
                                      "verification": "%s"
                                    }
                                    """.formatted(docType, docType.substring(0, 3), verification)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.exportSaleId").value(exportSaleId))
                .andExpect(jsonPath("$.docType").value(docType))
                .andExpect(jsonPath("$.verification").value(verification));
        }
    }

    @Test
    void fullLifecycleWithRevisionAndBr12Enforcement() throws Exception {
        AppUserDetails sales = userWithRole("fr43-sales-hp@test.local", "SALES");
        AppUserDetails mgmt = userWithRole("fr43-mgmt-hp@test.local", "MANAGEMENT");
        Long customerId = createCustomer();
        LocalDate etd = CompanyClock.today().plusDays(14);

        // 1. Create DRAFT without ETD -> submitDocs must reject until ETD is set
        JsonNode created = createDraft(sales, customerId, null);
        Long id = created.get("id").asLong();
        String reference = created.get("reference").asText();
        long version = created.get("version").asLong();
        assertThat(reference).startsWith("EXP-");

        mvc.perform(post(BASE + "/{id}/submit-docs", id)
                .with(user(sales)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":" + version + "}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        // 2. Partial PUT update adds ETD, then submitDocs -> PENDING_DOCS
        MvcResult updatedRes = mvc.perform(put(BASE + "/{id}", id)
                .with(user(sales)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"etd\":\"" + etd + "\",\"version\":" + version + "}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.etd").value(etd.toString()))
            .andReturn();
        version = json.readTree(updatedRes.getResponse().getContentAsString()).get("version").asLong();

        MvcResult submittedRes = mvc.perform(post(BASE + "/{id}/submit-docs", id)
                .with(user(sales)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":" + version + "}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("PENDING_DOCS"))
            .andExpect(jsonPath("$.docStatus").value("MISSING"))
            .andReturn();
        version = json.readTree(submittedRes.getResponse().getContentAsString()).get("version").asLong();

        // 3. BR-12 blocks docs-ready when required documents are missing
        mvc.perform(post(BASE + "/{id}/docs-ready", id)
                .with(user(mgmt)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":" + version + "}"))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.code").value("EXPORT_DOCS_INCOMPLETE"));

        // 4. Request revision requires a non-blank reason, then moves PENDING_DOCS -> REVISION_REQUIRED
        mvc.perform(post(BASE + "/{id}/request-revision", id)
                .with(user(mgmt)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":" + version + ",\"reason\":\"   \"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        MvcResult revisedRes = mvc.perform(post(BASE + "/{id}/request-revision", id)
                .with(user(mgmt)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":" + version + ",\"reason\":\"Attach all 4 verified export documents\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("REVISION_REQUIRED"))
            .andReturn();
        version = json.readTree(revisedRes.getResponse().getContentAsString()).get("version").asLong();

        // 5. Add all 4 BR-12 required documents (VERIFIED) and verify GET /{id}/documents
        addAllRequiredDocs(sales, id, "VERIFIED");

        mvc.perform(get(BASE + "/{id}/documents", id).with(user(sales)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(4))
            .andExpect(jsonPath("$[0].docType").value("EXPORT_PERMIT"));

        // 6. Resubmit REVISION_REQUIRED -> PENDING_DOCS (docStatus becomes PENDING), then docs-ready -> DOCS_READY
        MvcResult resubmittedRes = mvc.perform(post(BASE + "/{id}/submit-docs", id)
                .with(user(sales)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":" + version + "}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("PENDING_DOCS"))
            .andExpect(jsonPath("$.docStatus").value("PENDING"))
            .andReturn();
        version = json.readTree(resubmittedRes.getResponse().getContentAsString()).get("version").asLong();

        MvcResult readyRes = mvc.perform(post(BASE + "/{id}/docs-ready", id)
                .with(user(mgmt)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":" + version + "}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DOCS_READY"))
            .andExpect(jsonPath("$.docStatus").value("APPROVED"))
            .andReturn();
        version = json.readTree(readyRes.getResponse().getContentAsString()).get("version").asLong();

        // 7. Once DOCS_READY, edits, adding documents, and cancel are blocked (409 INVALID_STATUS)
        mvc.perform(put(BASE + "/{id}", id)
                .with(user(sales)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"destination\":\"Sweden\",\"version\":" + version + "}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        mvc.perform(post(BASE + "/{id}/documents", id)
                .with(user(sales)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"docType\":\"CUSTOMS_DECLARATION\",\"verification\":\"UNVERIFIED\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        mvc.perform(post(BASE + "/{id}/cancel", id)
                .with(user(mgmt)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":" + version + ",\"reason\":\"Too late\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        // 8. Dispatch DOCS_READY -> DISPATCHED
        mvc.perform(post(BASE + "/{id}/dispatch", id)
                .with(user(sales)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":" + version + "}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DISPATCHED"))
            .andExpect(jsonPath("$.docStatus").value("APPROVED"));

        // 9. GET /{id}, filtered list with paging fields, and audit_log entries
        mvc.perform(get(BASE + "/{id}", id).with(user(sales)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.reference").value(reference))
            .andExpect(jsonPath("$.status").value("DISPATCHED"));

        mvc.perform(get(BASE)
                .param("reference", reference)
                .param("status", "DISPATCHED")
                .param("page", "1")
                .param("pageSize", "10")
                .with(user(sales)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.page").value(1))
            .andExpect(jsonPath("$.pageSize").value(10))
            .andExpect(jsonPath("$.totalItems").value(1))
            .andExpect(jsonPath("$.items[0].id").value(id));

        Integer saleAuditCount = jdbc.queryForObject(
            "SELECT count(*) FROM admin.audit_log WHERE entity_type = 'sales.export_sales' AND entity_id = ?",
            Integer.class, id);
        assertThat(saleAuditCount).isGreaterThanOrEqualTo(6);

        Integer docAuditCount = jdbc.queryForObject(
            "SELECT count(*) FROM admin.audit_log WHERE entity_type = 'sales.export_documents'",
            Integer.class);
        assertThat(docAuditCount).isGreaterThanOrEqualTo(4);
    }

    @Test
    void dispatchReChecksBr12BeforeShipping() throws Exception {
        AppUserDetails sales = userWithRole("fr43-sales-disp@test.local", "SALES");
        AppUserDetails mgmt = userWithRole("fr43-mgmt-disp@test.local", "MANAGEMENT");
        Long customerId = createCustomer();

        JsonNode created = createDraft(sales, customerId, CompanyClock.today().plusDays(10));
        Long id = created.get("id").asLong();
        long version = created.get("version").asLong();

        addAllRequiredDocs(sales, id, "VERIFIED");

        MvcResult submitted = mvc.perform(post(BASE + "/{id}/submit-docs", id)
                .with(user(sales)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":" + version + "}"))
            .andExpect(status().isOk())
            .andReturn();
        version = json.readTree(submitted.getResponse().getContentAsString()).get("version").asLong();

        MvcResult ready = mvc.perform(post(BASE + "/{id}/docs-ready", id)
                .with(user(mgmt)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":" + version + "}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DOCS_READY"))
            .andReturn();
        version = json.readTree(ready.getResponse().getContentAsString()).get("version").asLong();

        // Simulate one required document becoming defective before dispatch
        jdbc.update("""
                UPDATE sales.export_documents
                SET verification = 'DEFECTIVE', defect_note = 'Certificate stamp unclear'
                WHERE export_sale_id = ? AND doc_type = 'PHYTOSANITARY'
                """, id);

        mvc.perform(post(BASE + "/{id}/dispatch", id)
                .with(user(sales)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":" + version + "}"))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.code").value("EXPORT_DOCS_INCOMPLETE"));
    }

    @Test
    void validationErrorsVersionConflictCancelAndNoDelete() throws Exception {
        AppUserDetails sales = userWithRole("fr43-sales-val@test.local", "SALES");
        AppUserDetails mgmt = userWithRole("fr43-mgmt-val@test.local", "MANAGEMENT");
        Long customerId = createCustomer();

        // Missing required customerId -> 400 VALIDATION_FAILED with fieldErrors
        mvc.perform(post(BASE)
                .with(user(sales)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"destination\":\"Germany\",\"currency\":\"EUR\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
            .andExpect(jsonPath("$.fieldErrors[0].field").value("customerId"));

        // Unsupported currency -> 400 VALIDATION_FAILED
        mvc.perform(post(BASE)
                .with(user(sales)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\":" + customerId + ",\"currency\":\"JPY\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        // Past ETD -> 400 VALIDATION_FAILED
        mvc.perform(post(BASE)
                .with(user(sales)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\":" + customerId + ",\"etd\":\""
                    + CompanyClock.today().minusDays(1) + "\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        JsonNode created = createDraft(sales, customerId, CompanyClock.today().plusDays(7));
        Long id = created.get("id").asLong();
        long version = created.get("version").asLong();

        // Defective document without defectNote -> 400 VALIDATION_FAILED
        mvc.perform(post(BASE + "/{id}/documents", id)
                .with(user(sales)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"docType\":\"EXPORT_PERMIT\",\"verification\":\"DEFECTIVE\",\"defectNote\":\"   \"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        // Stale version on PUT -> 409 VERSION_CONFLICT
        mvc.perform(put(BASE + "/{id}", id)
                .with(user(sales)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"destination\":\"France\",\"version\":999}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));

        // Wrong status on dispatch from DRAFT -> 409 INVALID_STATUS
        mvc.perform(post(BASE + "/{id}/dispatch", id)
                .with(user(sales)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":" + version + "}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("INVALID_STATUS"));

        // Cancel requires reason, then transitions DRAFT -> CANCELLED
        mvc.perform(post(BASE + "/{id}/cancel", id)
                .with(user(mgmt)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":" + version + ",\"reason\":\"  \"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        mvc.perform(post(BASE + "/{id}/cancel", id)
                .with(user(mgmt)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":" + version + ",\"reason\":\"Buyer cancelled order\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"));

        // Missing ID -> 404 NOT_FOUND; DELETE -> 405 METHOD_NOT_ALLOWED (BR-09)
        mvc.perform(get(BASE + "/{id}", 999_999_999L).with(user(sales)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("NOT_FOUND"));

        mvc.perform(delete(BASE + "/{id}", id).with(user(mgmt)).with(csrf()))
            .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void rbacEnforcesCustomersSalesPermissions() throws Exception {
        AppUserDetails sales = userWithRole("fr43-sales-rbac@test.local", "SALES");
        AppUserDetails mgmt = userWithRole("fr43-mgmt-rbac@test.local", "MANAGEMENT");
        AppUserDetails auditor = userWithRole("fr43-auditor-rbac@test.local", "AUDITOR");
        AppUserDetails compliance = userWithRole("fr43-compliance-rbac@test.local", "COMPLIANCE");

        Long customerId = createCustomer();
        JsonNode created = createDraft(sales, customerId, CompanyClock.today().plusDays(10));
        Long id = created.get("id").asLong();

        // SALES cannot invoke APPROVE actions (docs-ready, request-revision, cancel)
        mvc.perform(post(BASE + "/{id}/docs-ready", id)
                .with(user(sales)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":0}"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mvc.perform(post(BASE + "/{id}/request-revision", id)
                .with(user(sales)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":0,\"reason\":\"Not allowed\"}"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mvc.perform(post(BASE + "/{id}/cancel", id)
                .with(user(sales)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\":0,\"reason\":\"Not allowed\"}"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        // MANAGEMENT has READ + APPROVE only (cannot CREATE or UPDATE)
        mvc.perform(get(BASE + "/{id}", id).with(user(mgmt)))
            .andExpect(status().isOk());

        mvc.perform(post(BASE)
                .with(user(mgmt)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\":" + customerId + "}"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        // AUDITOR is read-only (can GET list/detail/documents, cannot mutate)
        mvc.perform(get(BASE).with(user(auditor)))
            .andExpect(status().isOk());
        mvc.perform(get(BASE + "/{id}", id).with(user(auditor)))
            .andExpect(status().isOk());
        mvc.perform(get(BASE + "/{id}/documents", id).with(user(auditor)))
            .andExpect(status().isOk());

        mvc.perform(put(BASE + "/{id}", id)
                .with(user(auditor)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"destination\":\"Blocked\",\"version\":0}"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        // COMPLIANCE has no access to CUSTOMERS_SALES
        mvc.perform(get(BASE).with(user(compliance)))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }
}
