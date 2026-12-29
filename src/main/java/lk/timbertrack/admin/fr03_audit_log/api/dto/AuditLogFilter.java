package lk.timbertrack.admin.fr03_audit_log.api.dto;

import java.time.LocalDate;

/**
 * FR-03.3 filters. Dates are Colombo calendar days, both inclusive. user, recordId and q are case-insensitive
 * "contains"; module and action are exact (case-insensitive). Every filter is optional.
 */
public record AuditLogFilter(String q, LocalDate dateFrom, LocalDate dateTo, String user, String module, String action,
        String recordId) {
}
