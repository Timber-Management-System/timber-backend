package lk.timbertrack.reporting.fr52_inventory_ageing.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.reporting.fr52_inventory_ageing.api.dto.InventoryAgeingResponse;
import lk.timbertrack.reporting.fr52_inventory_ageing.api.dto.InventoryAgeingRow;
import lk.timbertrack.reporting.fr52_inventory_ageing.api.dto.InventoryAgeingSummary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-52 Inventory ageing report: stock items with more than zero on hand, grouped by age bucket (read-only SQL). */
@Service
public class InventoryAgeingService {

    private static final List<String> BUCKETS = List.of("0-30", "31-60", "61-90", "90+");

    // Fixed SQL text only. Values from the request are always "?" parameters, never glued into the string.
    private static final String INNER = """
            SELECT s.id, s.item_code, s.item_type, sp.common_name AS species, s.grade, s.size, s.batch_no,
                   s.location_id, l.code AS location_code, l.name AS location_name,
                   s.on_hand_m3, s.reserved_m3, s.status,
                   (CURRENT_DATE - (s.created_at AT TIME ZONE 'UTC')::date) AS age_days,
                   CASE WHEN (CURRENT_DATE - (s.created_at AT TIME ZONE 'UTC')::date) <= 30 THEN '0-30'
                        WHEN (CURRENT_DATE - (s.created_at AT TIME ZONE 'UTC')::date) <= 60 THEN '31-60'
                        WHEN (CURRENT_DATE - (s.created_at AT TIME ZONE 'UTC')::date) <= 90 THEN '61-90'
                        ELSE '90+' END AS bucket
            FROM inventory.stock_items s
            LEFT JOIN inventory.locations l ON l.id = s.location_id
            LEFT JOIN admin.species sp ON sp.id = s.species_id
            WHERE s.on_hand_m3 > 0
              AND (CAST(? AS bigint) IS NULL OR s.location_id = ?)
              AND (CAST(? AS text) IS NULL OR s.status = ?)
            """;

    private static final String FROM_FILTERED =
            " FROM (" + INNER + ") r WHERE (CAST(? AS text) IS NULL OR r.bucket = ?)";

    // Request sort name to fixed SQL column. Only these columns can be used in ORDER BY.
    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "ageDays", "r.age_days",
            "age_days", "r.age_days",
            "onHandM3", "r.on_hand_m3",
            "on_hand_m3", "r.on_hand_m3",
            "itemCode", "r.item_code",
            "item_code", "r.item_code",
            "status", "r.status",
            "bucket", "r.bucket",
            "id", "r.id");

    private final JdbcTemplate jdbc;

    public InventoryAgeingService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** One page of the report, with optional filters, plus the bucket summary for all filtered rows. */
    @Transactional(readOnly = true)
    public InventoryAgeingResponse report(PageQuery page, Long locationId, String status, String bucket, String sort) {
        if (bucket != null && !BUCKETS.contains(bucket)) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                    "bucket must be one of " + String.join(", ", BUCKETS));
        }
        String orderBy = orderBy(sort);

        Long total = jdbc.queryForObject("SELECT count(*) " + FROM_FILTERED, Long.class,
                locationId, locationId, status, status, bucket, bucket);

        List<InventoryAgeingRow> rows = jdbc.query("""
                SELECT r.id, r.item_code, r.item_type, r.species, r.grade, r.size, r.batch_no,
                       r.location_id, r.location_code, r.location_name,
                       r.on_hand_m3, r.reserved_m3, r.status, r.age_days, r.bucket
                """ + FROM_FILTERED + orderBy + " LIMIT ? OFFSET ?",
                (rs, i) -> new InventoryAgeingRow(
                        rs.getLong("id"),
                        rs.getString("item_code"),
                        rs.getString("item_type"),
                        rs.getString("species"),
                        rs.getString("grade"),
                        rs.getString("size"),
                        rs.getString("batch_no"),
                        rs.getObject("location_id", Long.class),
                        rs.getString("location_code"),
                        rs.getString("location_name"),
                        rs.getBigDecimal("on_hand_m3"),
                        rs.getBigDecimal("reserved_m3"),
                        rs.getString("status"),
                        rs.getInt("age_days"),
                        rs.getString("bucket")),
                locationId, locationId, status, status, bucket, bucket,
                page.size(), (long) page.pageIndex() * page.size());

        Map<String, InventoryAgeingSummary> byBucket = new LinkedHashMap<>();
        for (String b : BUCKETS) {
            byBucket.put(b, new InventoryAgeingSummary(b, 0, BigDecimal.ZERO));
        }
        jdbc.query("SELECT r.bucket, count(*) AS items, coalesce(sum(r.on_hand_m3), 0) AS volume_m3 "
                        + FROM_FILTERED + " GROUP BY r.bucket",
                rs -> {
                    String b = rs.getString("bucket");
                    if (byBucket.containsKey(b)) {
                        byBucket.put(b, new InventoryAgeingSummary(b, rs.getLong("items"), rs.getBigDecimal("volume_m3")));
                    }
                },
                locationId, locationId, status, status, bucket, bucket);

        return new InventoryAgeingResponse(rows, page.pageNumber(), page.size(),
                total == null ? 0 : total, new ArrayList<>(byBucket.values()));
    }

    /** Turns "field,dir" into a safe ORDER BY clause. Unknown fields are a 400 error. */
    private static String orderBy(String sort) {
        if (sort == null || sort.isBlank()) {
            return " ORDER BY r.age_days DESC, r.id ASC";
        }
        String[] parts = sort.split(",");
        String field = parts[0].trim();
        String column = SORT_COLUMNS.get(field);
        if (column == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Cannot sort by '" + field + "'");
        }
        String direction = parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim()) ? "ASC" : "DESC";
        return " ORDER BY " + column + " " + direction + ", r.id ASC";
    }
}
