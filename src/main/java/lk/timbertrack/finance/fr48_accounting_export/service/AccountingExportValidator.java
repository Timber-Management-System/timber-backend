package lk.timbertrack.finance.fr48_accounting_export.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;

/** Pure FR-48 validation helpers shared across config, mapping, and export run services. */
public final class AccountingExportValidator {

    public static final Set<String> SYSTEMS = Set.of("QUICKBOOKS", "XERO", "CSV_FILE");
    public static final Set<String> MODES = Set.of("FILE_EXPORT", "API_SYNC");
    public static final Set<String> SCHEDULES = Set.of("MANUAL", "DAILY_2300", "WEEKLY_SUN_2300", "MONTHLY_END");
    public static final List<String> ORDERED_SCOPES = List.of("invoices", "payments", "supplierBills", "costJournals");
    public static final Set<String> SCOPES = Set.copyOf(ORDERED_SCOPES);
    public static final Set<String> TARGET_FORMATS = Set.of("CSV", "JSON", "QUICKBOOKS", "XERO");

    public static final int MAX_PERIOD_DAYS = 366;
    public static final int SYSTEM_ITEM_MAX = 80;
    public static final int ACCOUNT_NAME_MAX = 100;
    public static final int OVERLAP_REASON_MAX = 200;

    private static final Pattern ACCOUNT_CODE_PATTERN = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9-]{1,19}$");
    private static final Pattern UNSAFE_FORMULA_PREFIX = Pattern.compile("^[=+\\-@\\t\\r].*");

    private AccountingExportValidator() {
    }

    public static String requireSystem(String raw) {
        String value = trimToNull(raw);
        if (value == null || !SYSTEMS.contains(value)) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                "Accounting system must be QUICKBOOKS, XERO, or CSV_FILE");
        }
        return value;
    }

    public static String requireMode(String raw) {
        String value = trimToNull(raw);
        if (value == null || !MODES.contains(value)) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                "Export mode must be FILE_EXPORT or API_SYNC");
        }
        return value;
    }

    public static String requireSchedule(String raw) {
        String value = trimToNull(raw);
        if (value == null || !SCHEDULES.contains(value)) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                "Schedule must be MANUAL, DAILY_2300, WEEKLY_SUN_2300, or MONTHLY_END");
        }
        return value;
    }

    public static void validateTargetFormat(String raw) {
        if (raw == null) {
            return;
        }
        String value = raw.trim().toUpperCase();
        if (value.isEmpty() || !TARGET_FORMATS.contains(value)) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                "targetFormat must be CSV, JSON, QUICKBOOKS, or XERO");
        }
    }

    public static void validatePeriodCloseDay(Integer day) {
        if (day != null && (day < 1 || day > 31)) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                "periodCloseDay must be between 1 and 31");
        }
    }

    public static List<String> requireScopes(List<String> rawScopes) {
        if (rawScopes == null || rawScopes.isEmpty()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                "Select at least one ledger category to export");
        }
        Set<String> selected = new LinkedHashSet<>();
        for (String item : rawScopes) {
            String value = trimToNull(item);
            if (value == null || !SCOPES.contains(value)) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                    "Unsupported export scope: " + item);
            }
            selected.add(value);
        }
        List<String> canonical = new ArrayList<>();
        for (String scope : ORDERED_SCOPES) {
            if (selected.contains(scope)) {
                canonical.add(scope);
            }
        }
        return canonical;
    }

    public static void requirePeriodRange(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                "Both periodStart and periodEnd are required");
        }
        validateOptionalPeriodRange(start, end);
    }

    public static void validateOptionalPeriodRange(LocalDate start, LocalDate end) {
        if (start == null && end == null) {
            return;
        }
        if (start == null || end == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                "Both periodStart and periodEnd must be provided together");
        }
        if (end.isBefore(start)) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                "periodEnd cannot be earlier than periodStart");
        }
        long spanDays = ChronoUnit.DAYS.between(start, end);
        if (spanDays > MAX_PERIOD_DAYS) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                "Export period cannot exceed " + MAX_PERIOD_DAYS + " days");
        }
    }

    public static String requireSystemItem(String raw) {
        String value = trimToNull(raw);
        if (value == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "System item is required");
        }
        if (value.length() > SYSTEM_ITEM_MAX) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                "System item must be at most " + SYSTEM_ITEM_MAX + " characters");
        }
        rejectFormulaPrefix(value, "System item");
        return value;
    }

    public static String requireAccountCode(String raw) {
        String value = trimToNull(raw);
        if (value == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Account code is required");
        }
        if (!ACCOUNT_CODE_PATTERN.matcher(value).matches()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                "Account code must be 2-20 letters, digits, or hyphens starting with a letter or digit");
        }
        return value;
    }

    public static String requireAccountName(String raw) {
        String value = trimToNull(raw);
        if (value == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Account name is required");
        }
        if (value.length() > ACCOUNT_NAME_MAX) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                "Account name must be at most " + ACCOUNT_NAME_MAX + " characters");
        }
        rejectFormulaPrefix(value, "Account name");
        return value;
    }

    public static String validateOptionalDescription(String raw) {
        String value = trimToNull(raw);
        if (value == null) {
            return null;
        }
        if (value.length() > ACCOUNT_NAME_MAX) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                "Account name must be at most " + ACCOUNT_NAME_MAX + " characters");
        }
        rejectFormulaPrefix(value, "Account name");
        return value;
    }

    public static String requireReason(String raw) {
        String value = trimToNull(raw);
        if (value == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                "A non-blank adjustment reason is required");
        }
        return value;
    }

    public static String validateOverlapReason(String raw) {
        String value = trimToNull(raw);
        if (value != null && value.length() > OVERLAP_REASON_MAX) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                "Overlap reason must be at most " + OVERLAP_REASON_MAX + " characters");
        }
        return value;
    }

    public static String trimToNull(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static void rejectFormulaPrefix(String value, String fieldLabel) {
        if (UNSAFE_FORMULA_PREFIX.matcher(value).matches()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                fieldLabel + " cannot start with =, +, -, or @");
        }
    }
}
