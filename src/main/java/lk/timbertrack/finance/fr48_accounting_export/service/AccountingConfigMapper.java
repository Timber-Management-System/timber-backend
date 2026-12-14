package lk.timbertrack.finance.fr48_accounting_export.service;

import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountingConfigRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountingConfigResponse;
import lk.timbertrack.finance.fr48_accounting_export.domain.AccountingConfig;

/** Plain Java mapping between AccountingConfig and its DTOs. Add a field here when you add a column. */
public final class AccountingConfigMapper {

    private AccountingConfigMapper() {
    }

    public static AccountingConfigResponse toResponse(AccountingConfig e) {
        return new AccountingConfigResponse(
                e.getId(),
                e.getTargetFormat(),
                e.getPeriodCloseDay(),
                e.getActive(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(AccountingConfigRequest r, AccountingConfig e) {
        if (r.targetFormat() != null) {
            e.setTargetFormat(r.targetFormat());
        }
        if (r.periodCloseDay() != null) {
            e.setPeriodCloseDay(r.periodCloseDay());
        }
        if (r.active() != null) {
            e.setActive(r.active());
        }
    }
}
