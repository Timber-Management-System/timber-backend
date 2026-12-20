package lk.timbertrack.licence.fr09_permit_documents.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;

/** Build a compliance report from the verified documents uploaded in the period. scope = one category or ALL. */
public record ComplianceReportRequest(
        @NotNull LocalDate periodFrom,
        @NotNull LocalDate periodTo,
        @Pattern(regexp = "ALL|COMPANY_LICENCE|FELLING_PERMIT|TRANSPORT_PERMIT") String scope) {
}
