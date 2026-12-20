package lk.timbertrack.sales.fr43_export_sales;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

/**
 * FR-43 export sales as the page uses them: Sales records the order and uploads the documents, the approver verifies,
 * sends back for a targeted revision and releases (BR-12, BR-07), Transport dispatches.
 */
class ExportSalePageIntegrationTest extends ApiTestBase {

    private static final String BASE = "/api/v1/sales/export-sales";
    private static final List<String> REQUIRED = List.of("EXPORT_PERMIT", "COMMERCIAL_INVOICE", "PACKING_LIST", "PHYTOSANITARY");

    private long sales;
    private long approver;
    private long transport;
    private final LocalDate today = CompanyClock.today();

    @BeforeEach
    void users() {
        sales = createUser("SALES");
        approver = createUser("MANAGEMENT");
        transport = createUser("TRANSPORT");
        signInAsUser(sales);
    }

    private Map<String, Object> order(boolean draft) {
        Map<String, Object> in = new LinkedHashMap<>();
        in.put("orderDate", today.toString());
        in.put("etd", today.plusDays(20).toString());
        in.put("customerName", "Nordic Timber AB");
        in.put("destinationCountry", "Sweden");
        in.put("incoterm", "FOB Colombo");
        in.put("container", "1 × 20 ft");
        in.put("speciesGrade", "Teak A");
        in.put("currency", "USD");
        in.put("volumeM3", 18.5);
        in.put("totalValue", 42000);
        in.put("note", "Kiln dried");
        in.put("draft", draft);
        return in;
    }

    private String create(boolean draft) throws Exception {
        return body(call(postJson(BASE, order(draft))).andExpect(status().isCreated())).get("id").asText();
    }

    private void uploadRequired(String id) throws Exception {
        for (String type : REQUIRED) {
            call(postJson(BASE + "/{id}/documents/{type}", Map.of("number", type + "-1", "fileName", type.toLowerCase() + ".pdf",
                    "mimeType", "application/pdf", "fileUrl", "blob:http://localhost/123"), id, type)).andExpect(status().isOk());
        }
    }

    private void verifyRequired(String id) throws Exception {
        for (String type : REQUIRED) {
            call(postJson(BASE + "/{id}/documents/{type}/verify", Map.of("status", "VERIFIED"), id, type)).andExpect(status().isOk());
        }
    }

    @Test
    void aDraftIsSubmittedOnlyWhenComplete() throws Exception {
        Map<String, Object> draft = order(true);
        draft.remove("etd");
        String id = body(call(postJson(BASE, draft)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.reference").value(org.hamcrest.Matchers.startsWith("EXP-")))
                .andExpect(jsonPath("$.orderStatus").value("DRAFT"))
                .andExpect(jsonPath("$.customerName").value("Nordic Timber AB"))
                .andExpect(jsonPath("$.speciesGrade").value("Teak A"))
                .andExpect(jsonPath("$.volumeM3").value(18.5))
                .andExpect(jsonPath("$.dispatchDate").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.documentStatus").value("MISSING"))
                .andExpect(jsonPath("$.documents.length()").value(6))
                .andExpect(jsonPath("$.documents[0].type").value("EXPORT_PERMIT"))
                .andExpect(jsonPath("$.documents[0].requiredBeforeDispatch").value(true))
                .andExpect(jsonPath("$.documents[5].afterLoading").value(true))).get("id").asText();

        call(postJson(BASE + "/{id}/stage", Map.of("orderStatus", "PENDING_DOCS"), id)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INCOMPLETE")).andExpect(jsonPath("$.details.field").value("etd"));
        call(putJson(BASE + "/{id}", order(false), id)).andExpect(status().isOk()).andExpect(jsonPath("$.orderStatus").value("PENDING_DOCS"));

        Map<String, Object> past = order(false);
        past.put("etd", today.minusDays(1).toString());
        call(postJson(BASE, past)).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        call(getJson(BASE + "?q={q}", "Nordic")).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[?(@.id == '" + id + "')].orderStatus").value(org.hamcrest.Matchers.hasItem("PENDING_DOCS")));
    }

    @Test
    void documentsAreVerifiedRevisedReleasedAndDispatched() throws Exception {
        String id = create(false);
        uploadRequired(id);
        call(getJson(BASE + "/{id}", id)).andExpect(jsonPath("$.documentStatus").value("PENDING"))
                .andExpect(jsonPath("$.documents[0].status").value("READY"))
                .andExpect(jsonPath("$.documents[0].verificationStatus").value("UNVERIFIED"))
                // A browser-only blob link is not kept.
                .andExpect(jsonPath("$.documents[0].fileUrl").doesNotExist())
                .andExpect(jsonPath("$.documents[0].fileName").value("export_permit.pdf"));

        signInAsUser(approver);
        // BR-12: nothing verified yet.
        call(postJson(BASE + "/{id}/approve", Map.of(), id)).andExpect(jsonPath("$.code").value("EXPORT_DOCS_INCOMPLETE"));
        call(postJson(BASE + "/{id}/documents/{type}/verify", Map.of("status", "DEFECTIVE"), id, "PHYTOSANITARY"))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("DEFECT_NOTE_REQUIRED"));
        call(postJson(BASE + "/{id}/documents/{type}/verify", Map.of("status", "VERIFIED"), id, "BILL_OF_LADING"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DOCUMENT_NOT_UPLOADED"));
        verifyRequired(id);
        call(postJson(BASE + "/{id}/request-revision", Map.of("note", "Phytosanitary certificate is out of date",
                "allowedDocTypes", List.of("PHYTOSANITARY"), "allowedFields", List.of("etd")), id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("REVISION_REQUIRED"))
                .andExpect(jsonPath("$.revisionRequest.allowedDocTypes[0]").value("PHYTOSANITARY"))
                .andExpect(jsonPath("$.documents[3].verificationStatus").value("DEFECTIVE"))
                .andExpect(jsonPath("$.documents[3].defectNote").value("Phytosanitary certificate is out of date"))
                .andExpect(jsonPath("$.documents[0].verificationStatus").value("VERIFIED"));

        signInAsUser(sales);
        Map<String, Object> locked = order(false);
        locked.put("totalValue", 50000);
        call(putJson(BASE + "/{id}", locked, id)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("FIELD_LOCKED"))
                .andExpect(jsonPath("$.details.fields[0]").value("totalValue"));
        Map<String, Object> later = order(false);
        later.put("etd", today.plusDays(30).toString());
        call(putJson(BASE + "/{id}", later, id)).andExpect(status().isOk()).andExpect(jsonPath("$.etd").value(today.plusDays(30).toString()))
                .andExpect(jsonPath("$.orderStatus").value("REVISION_REQUIRED"));
        call(postJson(BASE + "/{id}/documents/{type}", Map.of("number", "X", "fileName", "x.pdf"), id, "EXPORT_PERMIT"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DOCUMENT_LOCKED"));
        call(postJson(BASE + "/{id}/resubmit-revision", Map.of(), id)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REVISION_DOCS_PENDING"));
        call(postJson(BASE + "/{id}/documents/{type}", Map.of("number", "PHY-2", "fileName", "phyto-new.pdf"), id, "PHYTOSANITARY"))
                .andExpect(status().isOk());
        call(postJson(BASE + "/{id}/resubmit-revision", Map.of(), id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("PENDING_DOCS"))
                .andExpect(jsonPath("$.lastRevisionSummary.note").value("Phytosanitary certificate is out of date"))
                .andExpect(jsonPath("$.revisionRequest").doesNotExist());

        // BR-07: Sales cannot release their own order.
        call(postJson(BASE + "/{id}/approve", Map.of(), id)).andExpect(status().isForbidden());
        signInAsUser(approver);
        call(postJson(BASE + "/{id}/documents/{type}/verify", Map.of("status", "VERIFIED"), id, "PHYTOSANITARY")).andExpect(status().isOk())
                .andExpect(jsonPath("$.documentStatus").value("APPROVED"));
        call(postJson(BASE + "/{id}/approve", Map.of("reason", "All documents in order"), id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("DOCS_READY"))
                .andExpect(jsonPath("$.decisionReason").value("All documents in order"));

        // Transport marks it dispatched (Sales may not).
        call(postJson(BASE + "/{id}/dispatch", Map.of("dispatchDate", today.toString()), id)).andExpect(status().isForbidden());
        signInAsUser(transport);
        call(postJson(BASE + "/{id}/dispatch", Map.of("dispatchDate", today.minusDays(1).toString()), id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("DISPATCH_BEFORE_ORDER"));
        call(postJson(BASE + "/{id}/dispatch", Map.of("dispatchDate", today.toString(), "note", "Seal 44871"), id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("DISPATCHED"))
                .andExpect(jsonPath("$.dispatchDate").value(today.toString()))
                .andExpect(jsonPath("$.dispatchNote").value("Seal 44871"));
        signInAsUser(sales);
        call(putJson(BASE + "/{id}", order(false), id)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_EDITABLE"));
    }

    @Test
    void anUploadedFileIsStoredAndServedBackForThePreview() throws Exception {
        String id = create(false);
        byte[] pdf = ("%PDF-1.4\n" + UUID.randomUUID() + "\n%%EOF").getBytes();
        call(multipart(BASE + "/{id}/documents/{type}/file", id, "EXPORT_PERMIT")
                .file(new MockMultipartFile("file", "permit.pdf", "application/pdf", pdf)).param("number", "EP-2026-14"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documents[0].status").value("READY"))
                .andExpect(jsonPath("$.documents[0].number").value("EP-2026-14"))
                .andExpect(jsonPath("$.documents[0].fileName").value("permit.pdf"))
                .andExpect(jsonPath("$.documents[0].mimeType").value("application/pdf"))
                .andExpect(jsonPath("$.documents[0].fileStored").value(true))
                .andExpect(jsonPath("$.documents[1].fileStored").doesNotExist());
        call(get(BASE + "/{id}/documents/{type}/file", id, "EXPORT_PERMIT")).andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.startsWith("inline")))
                .andExpect(content().bytes(pdf));
        call(get(BASE + "/{id}/documents/{type}/file", id, "PACKING_LIST")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_UPLOADED"));

        // Only PDF and images are kept.
        call(multipart(BASE + "/{id}/documents/{type}/file", id, "PACKING_LIST")
                .file(new MockMultipartFile("file", "list.txt", "text/plain", "just text".getBytes())).param("number", "PL-1"))
                .andExpect(jsonPath("$.code").value("FILE_TYPE_NOT_ALLOWED"));

        // Removing the document forgets the file.
        call(postJson(BASE + "/{id}/documents/{type}/remove", Map.of(), id, "EXPORT_PERMIT")).andExpect(status().isOk())
                .andExpect(jsonPath("$.documents[0].status").value("MISSING"))
                .andExpect(jsonPath("$.documents[0].fileStored").doesNotExist());
    }

    @Test
    void anApproverCannotReleaseTheirOwnOrderAndRejectNeedsAReason() throws Exception {
        signInAsUser(createUser("ADMIN"));
        String id = create(false);
        uploadRequired(id);
        verifyRequired(id);
        call(postJson(BASE + "/{id}/approve", Map.of(), id)).andExpect(jsonPath("$.code").value("SELF_APPROVAL_NOT_ALLOWED"));
        call(postJson(BASE + "/{id}/reject", Map.of("reason", " "), id)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("REASON_REQUIRED"));
        call(postJson(BASE + "/{id}/reject", Map.of("reason", "Buyer withdrew the order"), id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.decisionReason").value("Buyer withdrew the order"));
        call(postJson(BASE + "/{id}/reject", Map.of("reason", "Buyer withdrew the order"), id)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_DECIDED"));
    }
}
