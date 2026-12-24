package lk.timbertrack.finance.fr48_accounting_export.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.util.List;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingSnapshotItem;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ExportLineItem;

/** Compact JSON codec for text-stored FR-48 lists (scopes, overlap refs, mapping snapshots, export lines). */
public final class AccountingExportJson {

    private static final ObjectMapper MAPPER = JsonMapper.builder()
        .findAndAddModules()
        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
        .build();

    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {
    };
    private static final TypeReference<List<AccountMappingSnapshotItem>> SNAPSHOT_LIST = new TypeReference<>() {
    };
    private static final TypeReference<List<ExportLineItem>> LINE_LIST = new TypeReference<>() {
    };

    private AccountingExportJson() {
    }

    public static String write(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return MAPPER.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not serialize FR-48 JSON column", ex);
        }
    }

    public static String writePretty(Object value) {
        try {
            return MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not serialize FR-48 export JSON", ex);
        }
    }

    public static List<String> readStrings(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        try {
            return MAPPER.readValue(raw, STRING_LIST);
        } catch (JsonProcessingException ex) {
            return List.of();
        }
    }

    public static List<AccountMappingSnapshotItem> readSnapshot(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        try {
            return MAPPER.readValue(raw, SNAPSHOT_LIST);
        } catch (JsonProcessingException ex) {
            return List.of();
        }
    }

    public static List<ExportLineItem> readLines(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        try {
            return MAPPER.readValue(raw, LINE_LIST);
        } catch (JsonProcessingException ex) {
            return List.of();
        }
    }
}
