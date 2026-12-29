package lk.timbertrack.reporting.fr54_traceability_audit.api.dto;

import java.time.Instant;
import java.time.LocalDate;

/** A share (the frontend's SharedLink). revokedAt and revokedBy only once revoked. */
public record SharedLinkView(String id, String recipient, String email, String scope, LocalDate expiresOn, String createdBy,
        Instant createdAt, Instant revokedAt, String revokedBy) {
}
