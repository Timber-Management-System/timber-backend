package lk.timbertrack.licence.fr09_permit_documents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

class PermitDocumentIntegrationTest extends ApiTestBase {

    private static final String BASE = "/api/v1/licence-permit/permit-documents";

    private String tag;
    private String licenceNo;
    private String expiredNo;

    @BeforeEach
    void data() {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        LocalDate today = CompanyClock.today();
        licenceNo = "LIC-D" + tag;
        expiredNo = "LIC-DX" + tag;
        jdbc.update("""
                INSERT INTO licence.company_licences (licence_no, licence_type, issuing_authority, issued_on, expires_on, status)
                VALUES (?, 'SAWMILL', 'Forest Department', ?, ?, 'ACTIVE'), (?, 'SAWMILL', 'Forest Department', ?, ?, 'ACTIVE')
                """, licenceNo, today.minusYears(1), today.plusYears(1), expiredNo, today.minusYears(2), today.minusDays(1));
    }

    private static byte[] pdf(String text) {
        return ("%PDF-1.4\n% " + text + "\n1 0 obj << /Type /Catalog >> endobj\ntrailer << /Root 1 0 R >>\n%%EOF\n").getBytes(StandardCharsets.US_ASCII);
    }

    private static byte[] png() {
        return new byte[] {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
            0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
            0x08, 0x02, 0x00, 0x00, 0x00, (byte) 0x90, 0x77, 0x53, (byte) 0xDE,
            0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4E, 0x44, (byte) 0xAE, 0x42, 0x60, (byte) 0x82
        };
    }

    private static String sha256(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private MockMultipartHttpServletRequestBuilder upload(byte[] bytes, String ref, String checksum) {
        MockMultipartHttpServletRequestBuilder request = multipart(BASE).file(new MockMultipartFile("file", "licence-scan.pdf", "application/pdf", bytes));
        request.param("category", "COMPANY_LICENCE").param("linkedRef", ref).param("title", "Sawmill licence scan").param("note", "Original")
                .param("checksumSha256", checksum);
        return request;
    }

    @Test
    void uploadVerifyReplaceHoldAndReport() throws Exception {
        signInAs("COMPLIANCE");
        JsonNode linkable = body(call(getJson(BASE + "/linkable-permits")).andExpect(status().isOk()));
        boolean expiredFlag = false;
        for (JsonNode p : linkable) {
            if (expiredNo.equals(p.get("ref").asText())) {
                expiredFlag = p.get("expired").asBoolean();
            }
        }
        assertThat(expiredFlag).isTrue();

        byte[] first = pdf("first " + tag);
        call(upload(first, expiredNo, sha256(first)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("BR06_PERMIT_EXPIRED"));
        call(upload(first, licenceNo, "0".repeat(64)))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("CHECKSUM_MISMATCH"));
        JsonNode doc = body(call(upload(first, licenceNo, sha256(first))).andExpect(status().isCreated()));
        String id = doc.get("id").asText();
        assertThat(doc.get("docId").asText()).startsWith("DOC-");
        assertThat(doc.get("status").asText()).isEqualTo("PENDING_REVIEW");
        assertThat(doc.get("format").asText()).isEqualTo("PDF");
        assertThat(doc.get("checksumSha256").asText()).isEqualTo(sha256(first));
        assertThat(doc.get("retainUntil").asText()).isEqualTo(CompanyClock.today().plusYears(7).toString());
        assertThat(doc.get("audit").get(0).get("action").asText()).isEqualTo("UPLOADED");

        call(postJson(BASE + "/{id}/verify", Map.of(), id))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("SELF_APPROVAL_NOT_ALLOWED"));

        // The uploader replaces the scan with a second revision; the first is kept, superseded.
        byte[] second = pdf("second " + tag);
        MockMultipartHttpServletRequestBuilder replace = upload(second, licenceNo, sha256(second));
        replace.param("replacesId", id);
        JsonNode v2 = body(call(replace).andExpect(status().isCreated()));
        assertThat(v2.get("version").asInt()).isEqualTo(2);
        assertThat(v2.get("replacesDocId").asText()).isEqualTo(doc.get("docId").asText());
        JsonNode old = body(call(getJson(BASE + "/{id}", id)));
        assertThat(old.get("supersededByDocId").asText()).isEqualTo(v2.get("docId").asText());
        MockMultipartHttpServletRequestBuilder again = upload(pdf("third " + tag), licenceNo, null);
        again.param("replacesId", id);
        call(again).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_REPLACEABLE"));

        signInAs("COMPLIANCE");
        String v2Id = v2.get("id").asText();
        call(postJson(BASE + "/{id}/reject", Map.of("reason", ""), v2Id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("REASON_REQUIRED"));
        JsonNode verified = body(call(postJson(BASE + "/{id}/verify", Map.of("reason", "Matches the original"), v2Id)).andExpect(status().isOk()));
        assertThat(verified.get("status").asText()).isEqualTo("VERIFIED");
        call(postJson(BASE + "/{id}/reject", Map.of("reason", "Too late"), v2Id))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ALREADY_DECIDED"));

        // Stale optimistic-lock version is rejected with 409 VERSION_CONFLICT.
        call(postJson(BASE + "/{id}/legal-hold", Map.of("active", true, "reason", "Stale hold", "version", 0), v2Id))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));

        JsonNode held = body(call(postJson(BASE + "/{id}/legal-hold", Map.of("active", true, "reason", "Regulator audit 2026"), v2Id))
                .andExpect(status().isOk()));
        assertThat(held.get("legalHold").get("active").asBoolean()).isTrue();
        JsonNode released = body(call(postJson(BASE + "/{id}/legal-hold", Map.of("active", false, "reason", "Audit completed"), v2Id))
                .andExpect(status().isOk()));
        assertThat(released.get("legalHold").get("active").asBoolean()).isFalse();

        JsonNode report = body(call(postJson(BASE + "/compliance-reports", Map.of("periodFrom", CompanyClock.today().minusDays(1).toString(),
                "periodTo", CompanyClock.today().toString(), "scope", "COMPANY_LICENCE"))).andExpect(status().isCreated()));
        assertThat(report.get("category").asText()).isEqualTo("COMPLIANCE_REPORT");
        assertThat(report.get("status").asText()).isEqualTo("REGULATOR_READY");
        assertThat(json.convertValue(report.get("includedDocIds"), List.class)).contains(v2Id).doesNotContain(id);
        MvcResult pdfDownload = call(getJson(BASE + "/{id}/file", report.get("id").asText()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andReturn();
        assertThat(pdfDownload.getResponse().getContentAsByteArray()).isNotEmpty();

        JsonNode downloaded = body(call(getJson(BASE + "/{id}", report.get("id").asText())));
        assertThat(downloaded.get("audit").findValuesAsText("action")).contains("GENERATED", "DOWNLOADED");

        JsonNode page = body(call(getJson(BASE + "?linkedRef={ref}", licenceNo)).andExpect(status().isOk()));
        assertThat(page.get("totalItems").asLong()).isEqualTo(2);
    }

    @Test
    void validationInvalidFilesRejectPermissionsAndFilters() throws Exception {
        signInAs("COMPLIANCE");

        // Missing file or non-PDF/JPEG/PNG bytes -> 400 INVALID_FILE.
        call(multipart(BASE).param("category", "COMPANY_LICENCE").param("linkedRef", licenceNo).param("title", "Missing file"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_FILE"));

        MockMultipartFile plainText = new MockMultipartFile("file", "fake.pdf", "application/pdf", "not a pdf".getBytes(StandardCharsets.UTF_8));
        call(multipart(BASE).file(plainText).param("category", "COMPANY_LICENCE").param("linkedRef", licenceNo).param("title", "Fake PDF"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_FILE"));

        // Invalid category, missing title, unknown linkedRef -> 400 VALIDATION_FAILED.
        byte[] img = png();
        call(multipart(BASE).file(new MockMultipartFile("file", "scan.png", "image/png", img))
                .param("category", "COMPLIANCE_REPORT").param("linkedRef", licenceNo).param("title", "Wrong category"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        call(multipart(BASE).file(new MockMultipartFile("file", "scan.png", "image/png", img))
                .param("category", "COMPANY_LICENCE").param("linkedRef", "NO-SUCH-REF").param("title", "Unknown ref"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        // Compliance report validation: missing fields (fieldErrors) and inverted dates.
        call(postJson(BASE + "/compliance-reports", Map.of()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors").isNotEmpty());
        call(postJson(BASE + "/compliance-reports", Map.of(
                "periodFrom", CompanyClock.today().toString(),
                "periodTo", CompanyClock.today().minusDays(2).toString(),
                "scope", "ALL")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        // Upload PNG image, reject by another compliance user -> document and file remain archived (BR-09).
        String imgSha = sha256(img);
        JsonNode imgDoc = body(call(multipart(BASE).file(new MockMultipartFile("file", "stamp.png", "image/png", img))
                .param("category", "COMPANY_LICENCE").param("linkedRef", licenceNo).param("title", "Stamped image " + tag)
                .param("checksumSha256", imgSha))
                .andExpect(status().isCreated()));
        String imgId = imgDoc.get("id").asText();
        assertThat(imgDoc.get("format").asText()).isEqualTo("IMAGE");

        signInAs("COMPLIANCE");
        JsonNode rejected = body(call(postJson(BASE + "/{id}/reject", Map.of("reason", "Scan corner is blurred"), imgId))
                .andExpect(status().isOk()));
        assertThat(rejected.get("status").asText()).isEqualTo("REJECTED");
        assertThat(rejected.get("decisionReason").asText()).isEqualTo("Scan corner is blurred");

        // List filters by format, status, category and q (SHA-256).
        JsonNode filtered = body(call(getJson(BASE + "?category=COMPANY_LICENCE&status=REJECTED&format=IMAGE&q={sha}", imgSha))
                .andExpect(status().isOk()));
        assertThat(filtered.get("totalItems").asLong()).isEqualTo(1);

        // Permissions: AUDITOR can read and download, cannot upload/verify/hold/report; DELETE is 405 (BR-09).
        signInAs("AUDITOR");
        call(getJson(BASE)).andExpect(status().isOk());
        call(getJson(BASE + "/linkable-permits")).andExpect(status().isOk());
        call(getJson(BASE + "/{id}", imgId)).andExpect(status().isOk());
        call(getJson(BASE + "/{id}/file", imgId)).andExpect(status().isOk()).andExpect(header().string("Content-Type", "image/png"));
        call(multipart(BASE).file(new MockMultipartFile("file", "scan.png", "image/png", img))
                .param("category", "COMPANY_LICENCE").param("linkedRef", licenceNo).param("title", "Auditor upload"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
        call(postJson(BASE + "/compliance-reports", Map.of(
                "periodFrom", CompanyClock.today().minusDays(1).toString(),
                "periodTo", CompanyClock.today().toString(),
                "scope", "ALL")))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
        call(delete(BASE + "/" + imgId))
                .andExpect(status().isMethodNotAllowed()).andExpect(jsonPath("$.code").value("DELETE_NOT_ALLOWED"));
    }
}
