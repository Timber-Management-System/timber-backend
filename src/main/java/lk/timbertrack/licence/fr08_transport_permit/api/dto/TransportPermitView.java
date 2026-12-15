package lk.timbertrack.licence.fr08_transport_permit.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** A transport permit as the screens show it (frontend TransportPermit). logs are the QR-tagged logs it covers. */
public record TransportPermitView(
        String id,
        String permitId,
        String scope,
        String tripOrConsignmentRef,
        String deliveryNoteRef,
        String parentFellingPermit,
        String vehicleAndRoute,
        String driverName,
        BigDecimal volumeM3,
        int qrLogCount,
        List<String> selectedLogIds,
        List<TransportFormOptions.Log> logs,
        String traceableLogsSummary,
        int scheduledTripsCount,
        int completedTripsCount,
        String documentName,
        LocalDate issuedDate,
        LocalDate expiryDate,
        Long expiresInHours,
        String status,
        String decisionReason,
        List<AuditEntry> auditTrail,
        Instant updatedAt,
        long version) {

    public record AuditEntry(String id, Instant timestamp, String actor, String action, String reason) {
    }
}
