package lk.timbertrack.finance.fr48_accounting_export.service;

import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingResponse;
import lk.timbertrack.finance.fr48_accounting_export.domain.AccountMapping;

/** Plain Java mapping between AccountMapping and its DTOs. Add a field here when you add a column. */
public final class AccountMappingMapper {

    private AccountMappingMapper() {
    }

    public static AccountMappingResponse toResponse(AccountMapping e) {
        return new AccountMappingResponse(
                e.getId(),
                e.getConfigId(),
                e.getSourceType(),
                e.getAccountCode(),
                e.getDescription(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(AccountMappingRequest r, AccountMapping e) {
        if (r.sourceType() != null) {
            e.setSourceType(r.sourceType());
        }
        if (r.accountCode() != null) {
            e.setAccountCode(r.accountCode());
        }
        if (r.description() != null) {
            e.setDescription(r.description());
        }
    }
}
