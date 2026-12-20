package lk.timbertrack.sales.fr43_export_sales.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * One export sale as the FR-43 page shows it (frontend ExportSaleItem), with its document checklist.
 * orderStatus: DRAFT, PENDING_DOCS, REVISION_REQUIRED, DOCS_READY, DISPATCHED, DELIVERED or CANCELLED.
 * documentStatus (BR-12): MISSING (a required document is not uploaded), PENDING (uploaded, not all verified, or one
 * is defective) or APPROVED.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ExportSaleView(
        String id,
        String reference,
        String salesOrderRef,
        String customerName,
        String destinationCountry,
        String incoterm,
        String currency,
        String speciesGrade,
        String container,
        BigDecimal volumeM3,
        BigDecimal totalValue,
        LocalDate orderDate,
        LocalDate etd,
        @JsonInclude(JsonInclude.Include.ALWAYS) LocalDate dispatchDate,
        String note,
        String orderStatus,
        String documentStatus,
        RevisionRequest revisionRequest,
        RevisionSummary lastRevisionSummary,
        List<Document> documents,
        String decisionReason,
        String dispatchNote,
        Instant updatedAt,
        Long version) {

    /**
     * status: MISSING or READY (uploaded). verificationStatus: UNVERIFIED, VERIFIED or DEFECTIVE.
     * requiredBeforeDispatch: BR-12. afterLoading: issued once the vessel is loaded (bill of lading). fileStored: the file
     * is kept by the server; read it from GET .../{id}/documents/{type}/file.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Document(String type, String number, String issuedBy, String fileName, String mimeType, String fileUrl, String status,
            String verificationStatus, String defectNote, Instant verifiedAt, boolean requiredBeforeDispatch, Boolean afterLoading,
            Boolean fileStored) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record RevisionRequest(String note, List<String> allowedDocTypes, List<String> allowedFields, Map<String, String> docDefectNotes,
            Instant requestedAt) {
    }

    public record RevisionSummary(String note, List<String> allowedDocTypes, List<String> allowedFields, Instant resubmittedAt) {
    }
}
