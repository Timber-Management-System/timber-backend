package lk.timbertrack.finance.fr48_accounting_export.service;

import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingResponse;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingSnapshotItem;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingView;
import lk.timbertrack.finance.fr48_accounting_export.domain.AccountMapping;

/** Plain Java mapping between AccountMapping and its DTOs. */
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
            e.getActive(),
            e.getAdjustmentReason(),
            e.getVersion(),
            e.getCreatedAt(),
            e.getCreatedBy(),
            e.getUpdatedAt(),
            e.getUpdatedBy());
    }

    public static AccountMappingView toView(AccountMapping e) {
        return new AccountMappingView(
            String.valueOf(e.getId()),
            e.getSourceType(),
            e.getAccountCode() == null ? "" : e.getAccountCode(),
            e.getDescription() == null ? e.getSourceType() : e.getDescription(),
            Boolean.TRUE.equals(e.getActive()),
            e.getUpdatedAt(),
            e.getAdjustmentReason(),
            e.getVersion());
    }

    public static AccountMappingSnapshotItem toSnapshotItem(AccountMapping e) {
        return new AccountMappingSnapshotItem(
            e.getSourceType(),
            e.getAccountCode() == null ? "" : e.getAccountCode(),
            e.getDescription() == null ? e.getSourceType() : e.getDescription());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(AccountMappingRequest r, AccountMapping e) {
        if (r.sourceType() != null) {
            e.setSourceType(r.sourceType().trim());
        }
        if (r.accountCode() != null) {
            e.setAccountCode(r.accountCode().trim());
        }
        if (r.description() != null) {
            e.setDescription(r.description().trim());
        }
    }
}
