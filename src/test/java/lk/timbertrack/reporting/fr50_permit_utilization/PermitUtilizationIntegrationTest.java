package lk.timbertrack.reporting.fr50_permit_utilization;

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

class PermitUtilizationIntegrationTest extends ApiTestBase {

    private static final String URL = "/api/v1/reports/permit-utilization";

    private String tag;
    private long fast;
    private long slow;

    @BeforeEach
    void permits() {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        LocalDate today = CompanyClock.today();
        Long licence = jdbc.queryForObject("""
                INSERT INTO licence.company_licences (licence_no, licence_type, issuing_authority, issued_on, expires_on, status)
                VALUES (?, 'TIMBER_DEALER', 'Forest Department', ?, ?, 'ACTIVE') RETURNING id
                """, Long.class, "LIC-U" + tag, today.minusYears(1), today.plusDays(20));
        Long site = jdbc.queryForObject("INSERT INTO site.sites (site_code, name) VALUES (?, ?) RETURNING id", Long.class, "U-" + tag, "Matale " + tag);
        Long species = jdbc.queryForObject("INSERT INTO admin.species (code, common_name) VALUES (?, ?) RETURNING id", Long.class, "UT" + tag, "Teak " + tag);
        fast = permit("FP-UF" + tag, licence, site, species, today);
        slow = permit("FP-US" + tag, licence, site, species, today);
        // 60 of 100 m³ in 51 days: 1.176 m³ a day, so the 40 left runs out in 35 days, before the 50 days left.
        entry(fast, species, 60, "APPROVED", today.minusDays(3));
        entry(fast, species, 50, "BLOCKED", today.minusDays(2));
        // 10 of 100 m³: about 20 m³ by the end, so 80 m³ would be lost.
        entry(slow, species, 10, "APPROVED", today.minusDays(40));
    }

    private long permit(String no, Long licence, Long site, Long species, LocalDate today) {
        Long id = jdbc.queryForObject("""
                INSERT INTO licence.felling_permits (permit_no, licence_id, site_id, issuing_authority, issued_on, valid_from, expires_on,
                                                     status, quota_type, total_quota_m3)
                VALUES (?, ?, ?, 'Forest Department', ?, ?, ?, 'ACTIVE', 'VOLUME', 100) RETURNING id
                """, Long.class, no, licence, site, today.minusDays(50), today.minusDays(50), today.plusDays(50));
        jdbc.update("INSERT INTO licence.permit_species_quotas (permit_id, species_id, quota_m3) VALUES (?, ?, 100)", id, species);
        return id;
    }

    private void entry(long permit, Long species, int m3, String status, LocalDate on) {
        jdbc.update("""
                INSERT INTO licence.felling_entries (permit_id, species_id, volume_m3, felled_on, log_count, status, block_code, block_reason)
                VALUES (?, ?, ?, ?, 4, ?, ?, ?)
                """, permit, species, m3, on, status, "BLOCKED".equals(status) ? "QUOTA_EXCEEDED" : null,
                "BLOCKED".equals(status) ? "Over the quota" : null);
    }

    private JsonNode row(JsonNode report, long permit) {
        for (JsonNode r : report.get("rows")) {
            if (r.get("permitId").asText().equals(String.valueOf(permit))) {
                return r;
            }
        }
        throw new AssertionError("no row for permit " + permit);
    }

    @Test
    void forecastsEachPermitAndListsExpiringDocuments() throws Exception {
        signInAs("MANAGEMENT");
        JsonNode report = body(call(getJson(URL)).andExpect(status().isOk()));
        assertThat(report.get("asOf").asText()).isEqualTo(CompanyClock.today().toString());
        assertThat(report.get("permits").findValuesAsText("reference")).contains("FP-UF" + tag, "FP-US" + tag);
        assertThat(report.get("entries").findValuesAsText("permitId")).contains(String.valueOf(fast), String.valueOf(slow));
        assertThat(report.get("documents").findValuesAsText("reference")).contains("LIC-U" + tag);

        JsonNode f = row(report, fast);
        assertThat(f.get("outlook").asText()).isEqualTo("RUNS_OUT_FIRST");
        assertThat(f.get("usedPct").decimalValue()).isEqualByComparingTo("60");
        assertThat(f.get("remainingM3").decimalValue()).isEqualByComparingTo("40");
        assertThat(f.get("blockedAttempts").asInt()).isEqualTo(1);
        assertThat(f.get("runsOutOn").asText()).isEqualTo(CompanyClock.today().plusDays(35).toString());
        assertThat(f.get("daysEarly").asLong()).isEqualTo(15);
        assertThat(f.get("lastFelling").asText()).isEqualTo(CompanyClock.today().minusDays(3).toString());

        JsonNode s = row(report, slow);
        assertThat(s.get("outlook").asText()).isEqualTo("UNDERUSED");
        assertThat(s.get("projectedUnusedM3").decimalValue()).isEqualByComparingTo("80.2");

        String csv = new String(call(get(URL + "?format=csv")).andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("permit-utilisation-")))
                .andReturn().getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
        assertThat(csv).startsWith("﻿Permit utilisation\r\nPermit,Site,");
        assertThat(csv).contains("FP-UF" + tag + ",Matale " + tag).contains("runs out first");
        assertThat(csv).contains("Licences and permits expiring within 90 days").contains("LIC-U" + tag + ",company licence");

        byte[] pdf = call(get(URL + "?format=pdf")).andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf")).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");

        byte[] xlsx = call(get(URL + "?format=xlsx")).andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString(".xlsx")))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(xlsx, 0, 2, StandardCharsets.US_ASCII)).isEqualTo("PK");
        String sheet = sheet(xlsx, "xl/worksheets/sheet1.xml");
        assertThat(sheet).contains("<t xml:space=\"preserve\">FP-UF" + tag + "</t>").contains("<v>60</v>");
        assertThat(sheet(xlsx, "xl/workbook.xml")).contains("name=\"Permit utilisation\"");
    }

    private static String sheet(byte[] xlsx, String name) throws java.io.IOException {
        try (java.util.zip.ZipInputStream zip = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(xlsx))) {
            for (java.util.zip.ZipEntry e = zip.getNextEntry(); e != null; e = zip.getNextEntry()) {
                if (e.getName().equals(name)) {
                    return new String(zip.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
        }
        throw new AssertionError(name + " missing");
    }

    @Test
    void refusesAnUnknownFormatAndUsersWithoutReports() throws Exception {
        signInAs("MANAGEMENT");
        call(getJson(URL + "?format=xml")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        signInAs("CUSTOMER");
        call(getJson(URL)).andExpect(status().isForbidden());
    }
}
