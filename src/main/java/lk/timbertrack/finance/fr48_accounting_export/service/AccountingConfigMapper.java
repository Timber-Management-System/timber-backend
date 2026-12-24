package lk.timbertrack.finance.fr48_accounting_export.service;

import java.time.LocalDate;
import java.util.List;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountingConfigRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountingConfigResponse;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountingConnectionResponse;
import lk.timbertrack.finance.fr48_accounting_export.domain.AccountingConfig;

/** Plain Java mapping between AccountingConfig and its DTOs. */
public final class AccountingConfigMapper {

    private static final List<String> DEFAULT_SCOPES = List.of("invoices", "payments", "supplierBills", "costJournals");

    private AccountingConfigMapper() {
    }

    public static AccountingConfigResponse toResponse(AccountingConfig e) {
        List<String> scopes = AccountingExportJson.readStrings(e.getScopes());
        return new AccountingConfigResponse(
            e.getId(),
            e.getTargetFormat(),
            e.getPeriodCloseDay(),
            e.getActive(),
            e.getAccountingSystem(),
            e.getExportMode(),
            scopes.isEmpty() ? DEFAULT_SCOPES : scopes,
            e.getPeriodStart(),
            e.getPeriodEnd(),
            e.getSchedule(),
            e.getVersion(),
            e.getCreatedAt(),
            e.getCreatedBy(),
            e.getUpdatedAt(),
            e.getUpdatedBy());
    }

    public static AccountingConnectionResponse toConnectionResponse(AccountingConfig e, String updatedByName) {
        List<String> scopes = AccountingExportJson.readStrings(e.getScopes());
        LocalDate today = CompanyClock.today();
        LocalDate start = e.getPeriodStart() != null ? e.getPeriodStart() : today.withDayOfMonth(1);
        LocalDate end = e.getPeriodEnd() != null ? e.getPeriodEnd() : today;
        return new AccountingConnectionResponse(
            e.getId(),
            e.getAccountingSystem() == null ? "CSV_FILE" : e.getAccountingSystem(),
            e.getExportMode() == null ? "FILE_EXPORT" : e.getExportMode(),
            scopes.isEmpty() ? DEFAULT_SCOPES : scopes,
            start,
            end,
            e.getSchedule() == null ? "MANUAL" : e.getSchedule(),
            e.getUpdatedAt(),
            updatedByName == null ? "System" : updatedByName,
            e.getVersion());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(AccountingConfigRequest r, AccountingConfig e) {
        if (r.targetFormat() != null) {
            e.setTargetFormat(r.targetFormat().trim());
        }
        if (r.periodCloseDay() != null) {
            e.setPeriodCloseDay(r.periodCloseDay());
        }
        if (r.active() != null) {
            e.setActive(r.active());
        }
        if (r.accountingSystem() != null) {
            e.setAccountingSystem(r.accountingSystem().trim());
        }
        if (r.exportMode() != null) {
            e.setExportMode(r.exportMode().trim());
        }
        if (r.scopes() != null) {
            e.setScopes(AccountingExportJson.write(r.scopes()));
        }
        if (r.periodStart() != null) {
            e.setPeriodStart(r.periodStart());
        }
        if (r.periodEnd() != null) {
            e.setPeriodEnd(r.periodEnd());
        }
        if (r.schedule() != null) {
            e.setSchedule(r.schedule().trim());
        }
    }
}
