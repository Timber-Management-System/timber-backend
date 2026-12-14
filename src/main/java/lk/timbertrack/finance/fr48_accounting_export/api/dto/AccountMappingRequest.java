package lk.timbertrack.finance.fr48_accounting_export.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one finance.account_mappings row under its parent. The parent id comes from the URL.
 */
public record AccountMappingRequest(
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String sourceType,
        @Size(max = 64) String accountCode,
        @Size(max = 4000) String description) {
}
