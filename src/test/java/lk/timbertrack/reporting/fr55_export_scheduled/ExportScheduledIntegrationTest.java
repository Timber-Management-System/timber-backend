package lk.timbertrack.reporting.fr55_export_scheduled;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.reporting.fr55_export_scheduled.service.ReportRunService;
import lk.timbertrack.reporting.fr55_export_scheduled.service.ScheduleService;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.MailSendException;

class ExportScheduledIntegrationTest extends ApiTestBase {

    private static final String BASE = "/api/v1/reports";

    @Autowired
    private ReportRunService runService;

    private String tag;

    @BeforeEach
    void mail() {
        tag = UUID.randomUUID().toString().substring(0, 6);
        when(mailSender.createMimeMessage()).thenAnswer(i -> new MimeMessage((Session) null));
    }

    private Map<String, Object> schedule(String report) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", "Weekly expiry " + tag);
        m.put("reportId", report);
        m.put("format", "CSV");
        m.put("frequency", "WEEKLY");
        m.put("day", 1);
        m.put("time", "07:00");
        m.put("coverage", "SNAPSHOT");
        m.put("recipients", "Compliance@Example.lk; owner@example.lk compliance@example.lk");
        m.put("active", true);
        return m;
    }

    private void expect422(Map<String, Object> body, String code) throws Exception {
        call(postJson(BASE + "/schedules", body)).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value(code));
    }

    @Test
    void schedulesRunsSharesAndRetries() throws Exception {
        signInAs("MANAGEMENT");
        JsonNode created = body(call(postJson(BASE + "/schedules", schedule("expiry"))).andExpect(status().isCreated()));
        String id = created.get("id").asText();
        assertThat(created.get("recipients").asText()).isEqualTo("compliance@example.lk, owner@example.lk");
        assertThat(created.get("time").asText()).isEqualTo("07:00");
        assertThat(created.get("owner").asText()).startsWith("Test ");
        assertThat(created.has("nextRunAt")).isTrue();
        assertThat(body(call(getJson(BASE + "/schedules")).andExpect(status().isOk())).findValuesAsText("id")).contains(id);

        JsonNode run = body(call(postJson(BASE + "/schedules/{id}/run", Map.of(), id)).andExpect(status().isOk()));
        assertThat(run.get("status").asText()).isEqualTo("DELIVERED");
        assertThat(run.get("reportId").asText()).isEqualTo("expiry");
        assertThat(run.get("by").asText()).startsWith("Test ");
        assertThat(run.get("sizeKb").asInt()).isPositive();
        verify(mailSender, times(1)).send(any(MimeMessage.class));
        assertThat(body(call(getJson(BASE + "/runs")).andExpect(status().isOk())).findValuesAsText("id")).contains(run.get("id").asText());

        byte[] csv = call(get(BASE + "/runs/{id}/file", run.get("id").asText())).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsByteArray();
        assertThat(new String(csv, StandardCharsets.UTF_8)).startsWith("﻿Document,Kind,Holder,Expires,Days left");

        JsonNode link = body(call(postJson(BASE + "/runs/{id}/share", Map.of("days", 3), run.get("id").asText())).andExpect(status().isCreated()));
        String token = link.get("token").asText();
        assertThat(link.get("path").asText()).isEqualTo(BASE + "/shared/" + token);
        String hash = jdbc.queryForObject("SELECT token_hash FROM reporting.shared_links WHERE id = ?", String.class, link.get("id").asLong());
        assertThat(hash).hasSize(64).isNotEqualTo(token);
        byte[] shared = call(get(BASE + "/shared/{t}", token)).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(shared).isEqualTo(csv);
        jdbc.update("UPDATE reporting.shared_links SET expires_at = now() - interval '1 minute' WHERE id = ?", link.get("id").asLong());
        call(get(BASE + "/shared/{t}", token)).andExpect(status().isGone()).andExpect(jsonPath("$.code").value("LINK_EXPIRED"));
        call(get(BASE + "/shared/{t}", "nope")).andExpect(status().isNotFound());
        call(postJson(BASE + "/runs/{id}/share", Map.of("days", 31), run.get("id").asText())).andExpect(status().isBadRequest());

        // A full mailbox: the run fails and says why.
        doThrow(new MailSendException("552 5.2.2 Mailbox full")).when(mailSender).send(any(MimeMessage.class));
        JsonNode failed = body(call(postJson(BASE + "/schedules/{id}/run", Map.of(), id)).andExpect(status().isOk()));
        assertThat(failed.get("status").asText()).isEqualTo("FAILED");
        assertThat(failed.get("error").asText()).isEqualTo("MAILBOX_FULL");
        call(postJson(BASE + "/runs/{id}/share", Map.of(), failed.get("id").asText())).andExpect(status().isConflict());

        // A second schedule to pause.
        Map<String, Object> ageing = schedule("inventory-ageing");
        ageing.put("name", "Ageing " + tag);
        String ageingId = body(call(postJson(BASE + "/schedules", ageing)).andExpect(status().isCreated())).get("id").asText();

        // Pause and resume.
        JsonNode paused = body(call(postJson(BASE + "/schedules/{id}/pause", Map.of(), ageingId)).andExpect(status().isOk()));
        assertThat(paused.get("active").asBoolean()).isFalse();
        assertThat(paused.has("nextRunAt")).isFalse();
        assertThat(body(call(postJson(BASE + "/schedules/{id}/resume", Map.of(), ageingId))).has("nextRunAt")).isTrue();
        call(postJson(BASE + "/schedules/{id}/pause", Map.of(), ageingId)).andExpect(status().isOk());

        // The job: a due schedule runs as the Scheduler and moves forward; a failed scheduled run is retried.
        org.mockito.Mockito.reset(mailSender);
        when(mailSender.createMimeMessage()).thenAnswer(i -> new MimeMessage((Session) null));
        jdbc.update("UPDATE reporting.report_schedules SET next_run_at = now() - interval '1 minute' WHERE id = ?", Long.valueOf(id));
        long retry = failed.get("id").asLong();
        jdbc.update("UPDATE reporting.report_runs SET requested_by = NULL, finished_at = now() - interval '20 minutes' WHERE id = ?", retry);
        assertThat(runService.runDue()).isGreaterThanOrEqualTo(2);
        JsonNode scheduled = null;
        for (JsonNode r : body(call(getJson(BASE + "/runs")))) {
            if (id.equals(r.path("scheduleId").asText()) && "Scheduler".equals(r.get("by").asText()) && r.get("id").asLong() != retry) {
                scheduled = r;
                break;
            }
        }
        assertThat(scheduled).isNotNull();
        assertThat(scheduled.get("status").asText()).isEqualTo("DELIVERED");
        assertThat(jdbc.queryForObject("SELECT next_run_at > now() FROM reporting.report_schedules WHERE id = ?", Boolean.class, Long.valueOf(id)))
                .isTrue();
        Map<String, Object> retried = jdbc.queryForMap("SELECT status, attempts FROM reporting.report_runs WHERE id = ?", retry);
        assertThat(retried.get("status")).isEqualTo("DELIVERED");
        assertThat(((Number) retried.get("attempts")).intValue()).isEqualTo(2);
    }

    @Test
    void producesEveryReportInTheCatalogAndKeepsMarginsPrivate() throws Exception {
        signInAs("ADMIN");
        insertRowsWithEmptyColumns();
        String margins = null;
        for (String report : ScheduleService.REPORTS) {
            Map<String, Object> body = schedule(report);
            body.put("name", report + " " + tag);
            String id = body(call(postJson(BASE + "/schedules", body)).andExpect(status().isCreated())).get("id").asText();
            JsonNode run = body(call(postJson(BASE + "/schedules/{id}/run", Map.of(), id)).andExpect(status().isOk()));
            assertThat(run.get("status").asText()).as(report).isEqualTo("DELIVERED");
            call(get(BASE + "/runs/{id}/file", run.get("id").asText())).andExpect(status().isOk());
            call(postJson(BASE + "/schedules/{id}/pause", Map.of(), id)).andExpect(status().isOk());
            if ("profitability".equals(report)) {
                margins = run.get("id").asText();
            }
        }
        // COMPLIANCE may create schedules but must not see margins.
        signInAs("COMPLIANCE");
        call(postJson(BASE + "/schedules", schedule("profitability"))).andExpect(status().isForbidden());
        call(get(BASE + "/runs/{id}/file", margins)).andExpect(status().isForbidden());
    }

    /** Stock with no type and a voided draft invoice with no dates, quantity or price are valid rows. */
    private void insertRowsWithEmptyColumns() {
        jdbc.update("INSERT INTO inventory.stock_items (item_code, on_hand_m3) VALUES (?, 0.5)", "NOTYPE-" + tag);
        Long customer = jdbc.queryForObject("INSERT INTO sales.customers (customer_code) VALUES (?) RETURNING id", Long.class,
                "CUS-" + tag);
        Long invoice = jdbc.queryForObject("""
                INSERT INTO sales.invoices (invoice_no, customer_id, status, void_reason)
                VALUES (?, ?, 'VOID', 'Raised by mistake') RETURNING id
                """, Long.class, "VOID-" + tag, customer);
        jdbc.update("INSERT INTO sales.invoice_lines (invoice_id) VALUES (?)", invoice);
    }

    @Test
    void logsADownloadInTheDeliveryLog() throws Exception {
        signInAs("MANAGEMENT");
        Map<String, Object> download = Map.of("reportId", "expiry", "format", "PDF", "rows", 3, "sizeBytes", 2500);
        JsonNode run = body(call(postJson(BASE + "/runs/downloads", download)).andExpect(status().isCreated()));
        assertThat(run.get("status").asText()).isEqualTo("DELIVERED");
        assertThat(run.has("scheduleId")).isFalse();
        assertThat(run.get("rows").asInt()).isEqualTo(3);
        assertThat(run.get("sizeKb").asInt()).isEqualTo(2);
        assertThat(run.get("by").asText()).startsWith("Test ");
        assertThat(body(call(getJson(BASE + "/runs")).andExpect(status().isOk())).findValuesAsText("id")).contains(run.get("id").asText());
        call(get(BASE + "/runs/{id}/file", run.get("id").asText())).andExpect(status().isNotFound());

        call(postJson(BASE + "/runs/downloads", Map.of("reportId", "nothing", "format", "PDF", "rows", 0, "sizeBytes", 0)))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("INVALID_REPORT"));
        call(postJson(BASE + "/runs/downloads", Map.of("reportId", "expiry", "format", "XLSX", "rows", 0, "sizeBytes", 0)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void checksSchedulesAndPermissions() throws Exception {
        signInAs("MANAGEMENT");
        Map<String, Object> s = schedule("expiry");
        s.put("name", "  ");
        expect422(s, "NAME_REQUIRED");
        s = schedule("expiry");
        s.put("time", "7:00");
        expect422(s, "INVALID_TIME");
        s = schedule("expiry");
        s.put("day", 8);
        expect422(s, "INVALID_DAY");
        s = schedule("expiry");
        s.put("frequency", "MONTHLY");
        s.put("day", 29);
        expect422(s, "INVALID_DAY");
        s = schedule("expiry");
        s.put("recipients", "ok@example.lk, not-an-email");
        expect422(s, "INVALID_EMAIL");
        s = schedule("expiry");
        s.put("recipients", " ");
        expect422(s, "RECIPIENT_REQUIRED");
        s = schedule("expiry");
        StringBuilder many = new StringBuilder();
        for (int i = 0; i < 11; i++) {
            many.append("r").append(i).append("@example.lk,");
        }
        s.put("recipients", many.toString());
        expect422(s, "TOO_MANY_RECIPIENTS");
        s = schedule("stock-secrets");
        expect422(s, "INVALID_REPORT");
        s = schedule("expiry");
        s.put("format", "DOCX");
        call(postJson(BASE + "/schedules", s)).andExpect(status().isBadRequest());

        // Daily: the day is ignored; a change keeps the owner.
        s = schedule("permit-utilization");
        s.put("frequency", "DAILY");
        s.put("day", 5);
        JsonNode daily = body(call(postJson(BASE + "/schedules", s)).andExpect(status().isCreated()));
        assertThat(daily.get("day").asInt()).isZero();
        String owner = daily.get("owner").asText();
        s.put("name", "Renamed " + tag);
        s.put("format", "PDF");
        signInAs("OWNER");
        JsonNode changed = body(call(putJson(BASE + "/schedules/{id}", s, daily.get("id").asText())).andExpect(status().isOk()));
        assertThat(changed.get("name").asText()).isEqualTo("Renamed " + tag);
        assertThat(changed.get("format").asText()).isEqualTo("PDF");
        assertThat(changed.get("owner").asText()).isEqualTo(owner);
        call(putJson(BASE + "/schedules/{id}", s, 999999999)).andExpect(status().isNotFound());

        signInAs("YARD_MANAGER");
        call(getJson(BASE + "/schedules")).andExpect(status().isOk());
        call(postJson(BASE + "/schedules", schedule("expiry"))).andExpect(status().isForbidden());
        call(postJson(BASE + "/schedules/{id}/run", Map.of(), daily.get("id").asText())).andExpect(status().isForbidden());
        signInAs("CUSTOMER");
        call(getJson(BASE + "/runs")).andExpect(status().isForbidden());
    }
}
