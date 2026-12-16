package lk.timbertrack.licence.fr09_permit_documents.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * A permit document or compliance report (frontend PermitDocument). version is the document's revision (1 = v1.0); a
 * replacement upload is the next revision and the earlier one is marked superseded (BR-09). fileUrl downloads the file.
 */
public record PermitDocumentView(
        String id,
        String docId,
        String title,
        String fileName,
        long fileSize,
        String format,
        String fileUrl,
        String category,
        String linkedRef,
        String linkedNote,
        Integer linkedCount,
        List<String> includedDocIds,
        LocalDate periodFrom,
        LocalDate periodTo,
        Instant uploadedAt,
        String uploadedBy,
        String status,
        LocalDate retainUntil,
        String note,
        String decisionReason,
        int version,
        String replacesDocId,
        String supersededByDocId,
        String checksumSha256,
        LegalHold legalHold,
        List<AuditEntry> audit) {

    public record LegalHold(boolean active, String reason, String by, Instant at) {
    }

    public record AuditEntry(Instant at, String action, String by, String note) {
    }
}
