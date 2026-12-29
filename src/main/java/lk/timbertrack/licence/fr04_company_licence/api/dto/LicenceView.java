package lk.timbertrack.licence.fr04_company_licence.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * One company licence as screens S-02.1 / S-02.2 show it (frontend CompanyLicence). status is derived from the
 * expiry date in Colombo days: active, expiring-soon (30 days or fewer) or expired (FR-04.6).
 */
public record LicenceView(
        String id,
        String licenceNumber,
        String licenceType,
        String issuingAuthority,
        LocalDate issueDate,
        LocalDate expiryDate,
        String status,
        long daysLeft,
        List<Document> documents,
        String remarks,
        List<Change> history,
        Instant updatedAt,
        long version) {

    public record Document(String id, String fileName, long sizeBytes, Instant uploadedAt, String uploadedBy, String fileId) {
    }

    /** kind: CREATED, CORRECTED, RENEWED or DOCUMENT (BR-09: every change kept with its reason). */
    public record Change(Instant at, String by, String kind, String reason, List<FieldChange> changes, String fileName) {
    }

    public record FieldChange(String field, String from, String to) {
    }
}
