package lk.timbertrack.reporting.fr52_inventory_ageing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.UUID;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;

class InventoryAgeingApiTest extends ApiTestBase {

    private long insertLocation(String key) {
        return jdbc.queryForObject(
                "INSERT INTO inventory.locations (code, name, type) VALUES (?, ?, 'YARD') RETURNING id",
                Long.class, "LOC-" + key, "Yard " + key);
    }

    /** Inserts a stock item with created_at exactly {@code daysAgo} days back (UTC date). */
    private long insertItem(String itemCode, Long locationId, String status, String m3, int daysAgo) {
        return jdbc.queryForObject("""
                INSERT INTO inventory.stock_items (item_code, item_type, location_id, on_hand_m3, status, created_at)
                VALUES (?, 'SAWN_TIMBER', ?, CAST(? AS numeric), ?, ((CURRENT_DATE - CAST(? AS integer))::timestamp AT TIME ZONE 'UTC'))
                RETURNING id
                """, Long.class, itemCode, locationId, m3, status, daysAgo);
    }

    @Test
    void groupsItemsByAgeBucketAndHidesZeroStock() throws Exception {
        String key = UUID.randomUUID().toString().substring(0, 8);
        long locationId = insertLocation(key);
        insertItem("AGE-" + key + "-0-30", locationId, "AVAILABLE", "10.000", 5);
        insertItem("AGE-" + key + "-31-60", locationId, "AVAILABLE", "20.000", 45);
        insertItem("AGE-" + key + "-61-90", locationId, "RESERVED", "30.000", 75);
        insertItem("AGE-" + key + "-90+", locationId, "AVAILABLE", "40.000", 120);
        insertItem("AGE-" + key + "-ZERO", locationId, "AVAILABLE", "0.000", 5);

        signInAs("MANAGEMENT");

        JsonNode body = body(call(getJson("/api/v1/reports/inventory-ageing")
                .param("locationId", String.valueOf(locationId)))
                .andExpect(status().isOk()));

        assertThat(body.get("totalItems").asLong()).isEqualTo(4);
        assertThat(body.get("items")).hasSize(4);

        // Default sort: oldest first.
        JsonNode first = body.get("items").get(0);
        assertThat(first.get("itemCode").asText()).isEqualTo("AGE-" + key + "-90+");
        assertThat(first.get("bucket").asText()).isEqualTo("90+");
        assertThat(first.get("ageDays").asInt()).isEqualTo(120);
        assertThat(first.get("locationCode").asText()).isEqualTo("LOC-" + key);

        // Every item code has the matching bucket; the zero-stock item is hidden.
        java.util.Map<String, String> bucketByCode = new java.util.HashMap<>();
        body.get("items").forEach(row -> bucketByCode.put(row.get("itemCode").asText(), row.get("bucket").asText()));
        assertThat(bucketByCode)
                .containsEntry("AGE-" + key + "-0-30", "0-30")
                .containsEntry("AGE-" + key + "-31-60", "31-60")
                .containsEntry("AGE-" + key + "-61-90", "61-90")
                .containsEntry("AGE-" + key + "-90+", "90+")
                .doesNotContainKey("AGE-" + key + "-ZERO");

        // Summary has all 4 buckets, each with one item.
        assertThat(body.get("summary")).hasSize(4);
        for (JsonNode s : body.get("summary")) {
            assertThat(s.get("items").asLong()).isEqualTo(1);
        }
    }

    @Test
    void filtersByStatusAndBucket() throws Exception {
        String key = UUID.randomUUID().toString().substring(0, 8);
        long locationId = insertLocation(key);
        insertItem("FLT-" + key + "-A", locationId, "AVAILABLE", "10.000", 45);
        insertItem("FLT-" + key + "-B", locationId, "RESERVED", "10.000", 45);
        insertItem("FLT-" + key + "-C", locationId, "AVAILABLE", "10.000", 100);

        signInAs("MANAGEMENT");

        call(getJson("/api/v1/reports/inventory-ageing")
                .param("locationId", String.valueOf(locationId))
                .param("status", "AVAILABLE")
                .param("bucket", "31-60"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].itemCode").value("FLT-" + key + "-A"))
                .andExpect(jsonPath("$.summary[0].bucket").value("0-30"))
                .andExpect(jsonPath("$.summary[0].items").value(0));
    }

    @Test
    void rejectsUnknownBucketAndSortField() throws Exception {
        signInAs("MANAGEMENT");

        call(getJson("/api/v1/reports/inventory-ageing").param("bucket", "200+"))
                .andExpect(status().isBadRequest());

        call(getJson("/api/v1/reports/inventory-ageing").param("sort", "password,asc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void roleWithoutReportsPermissionGets403() throws Exception {
        signInAs("FIELD_TEAM");

        call(getJson("/api/v1/reports/inventory-ageing"))
                .andExpect(status().isForbidden());
    }
}
