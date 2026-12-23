package lk.timbertrack.finance.fr48_accounting_export.api.dto;

/** Immutable point-in-time snapshot of one active account mapping captured when an export batch runs. */
public record AccountMappingSnapshotItem(
    String systemItem,
    String accountCode,
    String accountName) {
}
