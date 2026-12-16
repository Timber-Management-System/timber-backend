package lk.timbertrack.reporting.fr51_felling_production;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FellingProductionIntegrationTest extends ApiTestBase {

    private static final String URL = "/api/v1/reports/felling-production";

    private String tag;
    private LocalDate day;

    @BeforeEach
    void data() {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        day = CompanyClock.today().minusDays(5);
        Long site = jdbc.queryForObject("INSERT INTO site.sites (site_code, name) VALUES (?, ?) RETURNING id", Long.class, "P-" + tag, "Ratnapura " + tag);
        Long species = jdbc.queryForObject("INSERT INTO admin.species (code, common_name) VALUES (?, ?) RETURNING id", Long.class, "PT" + tag, "Teak " + tag);
        Long wo = jdbc.queryForObject("INSERT INTO felling.work_orders (wo_no, site_id) VALUES (?, ?) RETURNING id", Long.class, "WO-P" + tag, site);
        for (int i = 0; i < 2; i++) {
            Long tree = jdbc.queryForObject("""
                    INSERT INTO felling.felled_trees (work_order_id, species_id, felled_on, total_volume_m3, status)
                    VALUES (?, ?, ?, 1.5, 'LOGGED') RETURNING id
                    """, Long.class, wo, species, day);
            for (int l = 0; l < 3; l++) {
                jdbc.update("INSERT INTO felling.logs (log_no, felled_tree_id, species_id, volume_m3) VALUES (?, ?, ?, 0.5)",
                        "LOG-P" + tag + "-" + i + l, tree, species);
            }
        }
        jdbc.update("""
                INSERT INTO felling.felled_trees (work_order_id, species_id, felled_on, total_volume_m3, status, void_reason)
                VALUES (?, ?, ?, 9, 'VOIDED', 'Wrong tree')
                """, wo, species, day);

        Long machine = jdbc.queryForObject("INSERT INTO sawmill.machines (machine_code, name) VALUES (?, ?) RETURNING id", Long.class,
                "M-" + tag, "Band Saw " + tag);
        Long order = jdbc.queryForObject("""
                INSERT INTO sawmill.processing_orders (order_no, machine_id, species_id, status) VALUES (?, ?, ?, 'COMPLETED') RETURNING id
                """, Long.class, "PO-P" + tag, machine, species);
        jdbc.update("INSERT INTO sawmill.processing_inputs (order_id, volume_m3) VALUES (?, 2.0), (?, 2.0)", order, order);
        Long output = jdbc.queryForObject("""
                INSERT INTO sawmill.production_outputs (output_no, order_id, batch_no, produced_on, total_m3, status)
                VALUES (?, ?, ?, ?, 2.2, 'SAVED') RETURNING id
                """, Long.class, "OUT-P" + tag, order, "B-P" + tag, day.plusDays(2));
        jdbc.update("""
                INSERT INTO sawmill.production_wastage (output_id, type, volume_m3, disposal) VALUES
                    (?, 'Sawdust', 0.6, 'Sold'), (?, 'slab', 0.8, 'reused'), (?, 'Rot', 0.4, 'Discarded')
                """, output, output, output);
        // A draft output never counts.
        Long other = jdbc.queryForObject("INSERT INTO sawmill.processing_orders (order_no, status) VALUES (?, 'IN_PROGRESS') RETURNING id",
                Long.class, "PO-D" + tag);
        jdbc.update("INSERT INTO sawmill.production_outputs (output_no, order_id, batch_no, produced_on, total_m3, status) VALUES (?, ?, ?, ?, 1, 'DRAFT')",
                "OUT-D" + tag, other, "B-D" + tag, day);
    }

    @Test
    void reportsFellingAndYieldInTheVolumeSettings() throws Exception {
        signInAs("MANAGEMENT");
        JsonNode report = body(call(getJson(URL + "?from={f}", day.minusDays(1))).andExpect(status().isOk()));
        assertThat(report.get("settings").get("method").asText()).isEqualTo("SMALIAN");
        assertThat(report.get("settings").get("yieldTargetPct").decimalValue()).isEqualByComparingTo("50");

        JsonNode felling = null;
        for (JsonNode f : report.get("felling")) {
            if (f.get("site").asText().equals("Ratnapura " + tag)) {
                felling = f;
            }
        }
        assertThat(felling).isNotNull();
        assertThat(felling.get("trees").asInt()).isEqualTo(2);
        assertThat(felling.get("logs").asInt()).isEqualTo(6);
        assertThat(felling.get("volumeM3").decimalValue()).isEqualByComparingTo("3.0");
        assertThat(felling.get("species").asText()).isEqualTo("Teak " + tag);
        assertThat(felling.get("basis").asText()).isEqualTo("UNDER_BARK");

        assertThat(report.get("runs").findValuesAsText("orderId")).contains("PO-P" + tag).doesNotContain("PO-D" + tag);
        JsonNode run = null;
        for (JsonNode r : report.get("runs")) {
            if (r.get("orderId").asText().equals("PO-P" + tag)) {
                run = r;
            }
        }
        assertThat(run.get("machine").asText()).isEqualTo("Band Saw " + tag);
        assertThat(run.get("logs").asInt()).isEqualTo(2);
        assertThat(run.get("inputM3").decimalValue()).isEqualByComparingTo("4.0");
        assertThat(run.get("outputM3").decimalValue()).isEqualByComparingTo("2.2");
        assertThat(run.get("wastage").get("SAWDUST").decimalValue()).isEqualByComparingTo("0.6");
        assertThat(run.get("wastage").get("SLABS").decimalValue()).isEqualByComparingTo("0.8");
        assertThat(run.get("wastage").get("DEFECTS").decimalValue()).isEqualByComparingTo("0.4");
        assertThat(run.get("wastage").get("TRIMMINGS").decimalValue()).isEqualByComparingTo("0");
        assertThat(run.get("byProductM3").decimalValue()).isEqualByComparingTo("1.4");

        // Outside the period nothing of this test is listed.
        JsonNode before = body(call(getJson(URL + "?from={f}&to={t}", day.minusDays(30), day.minusDays(1))).andExpect(status().isOk()));
        assertThat(before.get("runs").findValuesAsText("orderId")).doesNotContain("PO-P" + tag);

        String csv = new String(call(get(URL + "?format=csv&from={f}", day.minusDays(1))).andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8")).andReturn().getResponse().getContentAsByteArray(),
                StandardCharsets.UTF_8);
        assertThat(csv).contains(day + ",Ratnapura " + tag + ",,Teak " + tag + ",2,6,3");
        assertThat(csv).contains("PO-P" + tag + "," + day.plusDays(2) + ",Band Saw " + tag + ",Teak " + tag + ",2,4,2.2,55,1.8,1.4,");
        byte[] pdf = call(get(URL + "?format=pdf")).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
        byte[] xlsx = call(get(URL + "?format=xlsx")).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(xlsx, 0, 2, StandardCharsets.US_ASCII)).isEqualTo("PK");
    }

    @Test
    void refusesBadDates() throws Exception {
        signInAs("MANAGEMENT");
        call(getJson(URL + "?from=yesterday")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        call(getJson(URL + "?from=2026-06-02&to=2026-06-01")).andExpect(status().isBadRequest());
        signInAs("CUSTOMER");
        call(getJson(URL)).andExpect(status().isForbidden());
    }
}
