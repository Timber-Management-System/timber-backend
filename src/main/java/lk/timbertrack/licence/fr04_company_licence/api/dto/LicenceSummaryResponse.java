package lk.timbertrack.licence.fr04_company_licence.api.dto;

/** FR-04.1 summary cards. */
public record LicenceSummaryResponse(long total, long active, long expiringSoon, long expired) {
}
