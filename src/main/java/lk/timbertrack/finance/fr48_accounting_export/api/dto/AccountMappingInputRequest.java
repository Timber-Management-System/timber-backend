package lk.timbertrack.finance.fr48_accounting_export.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body for POST /finance/accounting-export/mappings and PUT /finance/accounting-export/mappings/{id}. */
public record AccountMappingInputRequest(
    @NotBlank @Size(max = 80) String systemItem,
    @NotBlank @Size(max = 20) String accountCode,
    @NotBlank @Size(max = 100) String accountName,
    Long version) {
}
