package lk.timbertrack.finance.fr48_accounting_export.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Immutable posted-ledger line frozen on an export run so CSV and JSON downloads always match. */
public record ExportLineItem(
    LocalDate postingDate,
    String scope,
    String systemItem,
    String accountCode,
    String accountName,
    String currency,
    BigDecimal amount) {
}
