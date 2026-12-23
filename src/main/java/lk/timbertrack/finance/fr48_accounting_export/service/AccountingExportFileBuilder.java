package lk.timbertrack.finance.fr48_accounting_export.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingSnapshotItem;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ExportLineItem;
import lk.timbertrack.finance.fr48_accounting_export.domain.ExportRun;

/**
 * Pure CSV and JSON accounting export generator.
 * Prepends UTF-8 BOM on CSV files for Windows Excel compatibility and neutralizes CSV formula injection (DDE)
 * on string cells while keeping numeric amounts unprefixed.
 */
public final class AccountingExportFileBuilder {

    public static final String CSV_CONTENT_TYPE = "text/csv;charset=utf-8";
    public static final String JSON_CONTENT_TYPE = "application/json;charset=utf-8";

    private static final String UTF8_BOM = "\uFEFF";
    private static final Pattern FORMULA_START = Pattern.compile("^[=+\\-@\\t\\r].*");
    private static final String CSV_HEADER_ROW = String.join(",",
        "RunReference",
        "PostingDate",
        "PeriodStart",
        "PeriodEnd",
        "Scope",
        "SystemItem",
        "AccountCode",
        "AccountName",
        "Currency",
        "Amount");

    private AccountingExportFileBuilder() {
    }

    public record RenderedFile(String fileName, String contentType, byte[] content) {
    }

    public static String defaultFormatForMode(String mode) {
        return "API_SYNC".equalsIgnoreCase(mode) ? "json" : "csv";
    }

    public static String buildFileName(String reference, LocalDate periodStart, String format) {
        String safeRef = (reference == null ? "export" : reference).replaceAll("[^A-Za-z0-9._-]", "_");
        String periodTag = periodStart == null ? "batch" : String.format("%04d-%02d", periodStart.getYear(), periodStart.getMonthValue());
        String ext = "json".equalsIgnoreCase(format) ? "json" : "csv";
        return "timbertrack-" + safeRef + "-" + periodTag + "." + ext;
    }

    public static RenderedFile render(ExportRun run, String requestedFormat) {
        String format = requestedFormat == null || requestedFormat.isBlank()
            ? defaultFormatForMode(run.getExportMode())
            : requestedFormat.trim().toLowerCase(Locale.ROOT);
        if (!"csv".equals(format) && !"json".equals(format)) {
            format = defaultFormatForMode(run.getExportMode());
        }

        String reference = run.getReference() != null ? run.getReference() : "ACC-" + run.getId();
        String fileName = buildFileName(reference, run.getPeriodStart(), format);
        List<AccountMappingSnapshotItem> snapshot = AccountingExportJson.readSnapshot(run.getMappingSnapshot());
        List<ExportLineItem> lines = AccountingExportJson.readLines(run.getExportLines());
        List<String> scopes = AccountingExportJson.readStrings(run.getScopes());
        List<String> overlapRefs = AccountingExportJson.readStrings(run.getOverlapRefs());

        if ("json".equals(format)) {
            return new RenderedFile(fileName, JSON_CONTENT_TYPE,
                buildJsonBytes(run, reference, scopes, overlapRefs, snapshot, lines));
        }
        return new RenderedFile(fileName, CSV_CONTENT_TYPE,
            buildCsvBytes(run, reference, lines));
    }

    static byte[] buildCsvBytes(ExportRun run, String reference, List<ExportLineItem> lines) {
        StringBuilder sb = new StringBuilder();
        sb.append(UTF8_BOM);
        sb.append(CSV_HEADER_ROW);
        String periodStart = run.getPeriodStart() == null ? "" : run.getPeriodStart().toString();
        String periodEnd = run.getPeriodEnd() == null ? "" : run.getPeriodEnd().toString();

        for (ExportLineItem line : lines) {
            sb.append("\r\n");
            String postingDate = line.postingDate() == null ? periodEnd : line.postingDate().toString();
            sb.append(escapeStringCell(reference)).append(',')
                .append(escapeStringCell(postingDate)).append(',')
                .append(escapeStringCell(periodStart)).append(',')
                .append(escapeStringCell(periodEnd)).append(',')
                .append(escapeStringCell(line.scope())).append(',')
                .append(escapeStringCell(line.systemItem())).append(',')
                .append(escapeStringCell(line.accountCode())).append(',')
                .append(escapeStringCell(line.accountName())).append(',')
                .append(escapeStringCell(line.currency())).append(',')
                .append(formatAmount(line.amount()));
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    static byte[] buildJsonBytes(
        ExportRun run,
        String reference,
        List<String> scopes,
        List<String> overlapRefs,
        List<AccountMappingSnapshotItem> snapshot,
        List<ExportLineItem> lines) {

        LocalDate postingDate = run.getPeriodEnd() != null ? run.getPeriodEnd() : run.getPeriodStart();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("reference", reference);
        payload.put("system", run.getAccountingSystem() == null ? "CSV_FILE" : run.getAccountingSystem());
        payload.put("mode", run.getExportMode() == null ? "FILE_EXPORT" : run.getExportMode());
        payload.put("postingDate", postingDate == null ? null : postingDate.toString());
        Map<String, Object> period = new LinkedHashMap<>();
        period.put("start", run.getPeriodStart() == null ? null : run.getPeriodStart().toString());
        period.put("end", run.getPeriodEnd() == null ? null : run.getPeriodEnd().toString());
        payload.put("period", period);
        payload.put("scopes", scopes);
        payload.put("recordCount", run.getRowCount() == null ? 0 : run.getRowCount());
        Instant exportedAt = run.getCreatedAt() != null ? run.getCreatedAt() : Instant.now();
        payload.put("exportedAt", exportedAt.toString());
        payload.put("overlapFlag", Boolean.TRUE.equals(run.getOverlapFlag()));
        if (!overlapRefs.isEmpty()) {
            payload.put("overlapRefs", overlapRefs);
        }
        if (run.getOverlapReason() != null && !run.getOverlapReason().isBlank()) {
            payload.put("overlapReason", run.getOverlapReason());
        }
        payload.put("accountMappings", snapshot);
        payload.put("lines", lines);
        return AccountingExportJson.writePretty(payload).getBytes(StandardCharsets.UTF_8);
    }

    /** Neutralizes CSV formula injection (DDE) on string cells and escapes RFC 4180 delimiters. */
    public static String escapeStringCell(String raw) {
        String value = raw == null ? "" : raw;
        String safe = FORMULA_START.matcher(value).matches() ? "'" + value : value;
        if (safe.indexOf(',') >= 0 || safe.indexOf('"') >= 0 || safe.indexOf('\r') >= 0 || safe.indexOf('\n') >= 0) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }

    private static String formatAmount(BigDecimal amount) {
        BigDecimal value = amount == null ? BigDecimal.ZERO : amount;
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
