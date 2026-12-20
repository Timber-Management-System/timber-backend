package lk.timbertrack.reporting.fr54_traceability_audit.api.dto;

import java.time.LocalDate;

/** S-19.9 share the traceability record: who, their email, a permit number or ALL, and the last day of access. */
public record SharedLinkInput(String recipient, String email, String scope, LocalDate expiresOn) {
}
