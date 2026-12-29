package lk.timbertrack.admin.fr58_backup_config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import lk.timbertrack.admin.fr58_backup_config.service.SettingsService;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;

class BackupConfigIntegrationTest extends ApiTestBase {

    private static final String TOKEN = "test-backup-token";

    @Autowired
    PasswordEncoder passwordEncoder;
    @Autowired
    SettingsService settings;

    @Test
    void generalSettingsAreForEveryoneOtherSectionsForAdmins() throws Exception {
        signInAs("FIELD_TEAM");
        JsonNode general = body(call(getJson("/api/v1/settings/general")).andExpect(status().isOk()));
        assertThat(general.get("companyName").asText()).isNotBlank();
        assertThat(general.get("dateFormat").asText()).isEqualTo("dd/MM/yyyy");
        call(getJson("/api/v1/settings/security")).andExpect(status().isForbidden());
        call(putJson("/api/v1/settings/general", general)).andExpect(status().isForbidden());

        signInAs("ADMIN");
        JsonNode security = body(call(getJson("/api/v1/settings/security")).andExpect(status().isOk()));
        assertThat(security.get("maxFailedLogins").asInt()).isEqualTo(5);
        assertThat(security.get("mfaForAdmins").asBoolean()).isTrue();

        Map<String, Object> changed = json.convertValue(general, LinkedHashMap.class);
        changed.put("companyName", "Ceylon Timber Ltd");
        JsonNode saved = body(call(putJson("/api/v1/settings/general", changed)).andExpect(status().isOk()));
        assertThat(saved.get("companyName").asText()).isEqualTo("Ceylon Timber Ltd");
        assertThat(settings.companyName()).isEqualTo("Ceylon Timber Ltd");

        changed.put("timeZone", "Mars/Olympus");
        call(putJson("/api/v1/settings/general", changed)).andExpect(status().isBadRequest());
        Map<String, Object> weak = json.convertValue(security, LinkedHashMap.class);
        weak.put("mfaForAdmins", false);
        call(putJson("/api/v1/settings/security", weak)).andExpect(status().isBadRequest());
        call(putJson("/api/v1/settings/entry", Map.of("values", Map.of("deadlineDays", 5), "version", 99)))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));
        assertThat(settings.entryDeadlineDays()).isEqualTo(3);
        assertThat(settings.transportTolerancePct()).isEqualByComparingTo("2.0");
    }

    @Test
    void runNowRestoreAndTheBackupContainer() throws Exception {
        long admin = signInAs("ADMIN");
        jdbc.update("UPDATE auth.users SET password_hash = ? WHERE id = ?", passwordEncoder.encode("Admin-Pass-1"), admin);

        call(getJson("/api/v1/backups/schedule")).andExpect(status().isOk()).andExpect(jsonPath("$.time").value("02:00"));
        Map<String, Object> schedule = Map.of("enabled", true, "time", "01:30", "retentionDays", 21, "storageLocation", "LOCAL",
            "notifyOnFailure", true);
        call(putJson("/api/v1/backups/schedule", schedule)).andExpect(status().isOk()).andExpect(jsonPath("$.retentionDays").value(21));
        assertThat(jdbc.queryForObject("SELECT cron FROM admin.backup_schedule ORDER BY id LIMIT 1", String.class)).isEqualTo("0 30 1 * * *");

        // Run now: a MANUAL request the container picks up; only one at a time.
        JsonNode manual = body(call(postJson("/api/v1/backups", null)).andExpect(status().isAccepted()));
        assertThat(manual.get("type").asText()).isEqualTo("MANUAL");
        assertThat(manual.get("status").asText()).isEqualTo("RUNNING");
        assertThat(manual.get("createdBy").asText()).isEqualTo("Test ADMIN");
        call(postJson("/api/v1/backups", null)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("OPERATION_IN_PROGRESS"));

        mvc.perform(get("/api/v1/internal/backups/pending")).andExpect(status().isForbidden());
        JsonNode pending = internal(get("/api/v1/internal/backups/pending")).andExpect(status().isOk()).andReturnBody();
        assertThat(pending.get("backups").get(0).get("id").asLong()).isEqualTo(manual.get("id").asLong());

        Path dir = Path.of("target/test-backups");
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("manual.dump"), "dump-bytes");
        Map<String, Object> ok = new LinkedHashMap<>(Map.of("id", manual.get("id").asLong(), "status", "SUCCESS", "fileName", "manual.dump",
            "sizeBytes", 10, "sha256", "a".repeat(64)));
        internal(post("/api/v1/internal/backups/result").contentType(MediaType.APPLICATION_JSON).content(toJson(ok)))
            .andExpect(status().isOk());
        long id = manual.get("id").asLong();
        assertThat(body(call(getJson("/api/v1/backups/{id}", id))).get("status").asText()).isEqualTo("SUCCESS");
        assertThat(call(get("/api/v1/backups/{id}/download", id)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
            .isEqualTo("dump-bytes");

        // Restore: password again and the word RESTORE; a SAFETY backup runs first, then the restore.
        call(postJson("/api/v1/backups/{id}/restore", Map.of("password", "Admin-Pass-1", "confirmation", "restore please"), id))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_CONFIRMATION"));
        call(postJson("/api/v1/backups/{id}/restore", Map.of("password", "wrong", "confirmation", "RESTORE"), id))
            .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("INVALID_PASSWORD"));
        JsonNode restore = body(call(postJson("/api/v1/backups/{id}/restore", Map.of("password", "Admin-Pass-1", "confirmation", "RESTORE"), id))
            .andExpect(status().isAccepted()));
        assertThat(restore.get("restorePending").asBoolean()).isTrue();
        call(postJson("/api/v1/backups", null)).andExpect(status().isConflict());

        JsonNode work = internal(get("/api/v1/internal/backups/pending")).andReturnBody();
        JsonNode safety = work.get("backups").get(0);
        assertThat(safety.get("type").asText()).isEqualTo("SAFETY");
        assertThat(work.get("restores")).isEmpty(); // waits for the safety backup
        internal(post("/api/v1/internal/backups/result").contentType(MediaType.APPLICATION_JSON).content(toJson(Map.of(
            "id", safety.get("id").asLong(), "status", "SUCCESS", "fileName", "safety.dump", "sizeBytes", 5)))).andExpect(status().isOk());
        work = internal(get("/api/v1/internal/backups/pending")).andReturnBody();
        assertThat(work.get("restores").get(0).get("fileName").asText()).isEqualTo("manual.dump");
        internal(post("/api/v1/internal/backups/{id}/restore-result", id).contentType(MediaType.APPLICATION_JSON)
            .content("{\"success\":true}")).andExpect(status().isOk());
        JsonNode restored = body(call(getJson("/api/v1/backups/{id}", id)));
        assertThat(restored.get("restorePending").asBoolean()).isFalse();
        assertThat(restored.path("restoredAt").isMissingNode()).isFalse();

        // A scheduled backup that fails tells the administrators (FR-58, FR-56).
        internal(post("/api/v1/internal/backups/result").contentType(MediaType.APPLICATION_JSON)
            .content("{\"status\":\"FAILED\",\"error\":\"disk full\"}")).andExpect(status().isOk());
        JsonNode notes = body(call(getJson("/api/v1/notifications")));
        assertThat(notes.get("items").get(0).get("event").asText()).isEqualTo("job-failed");

        JsonNode summary = body(call(getJson("/api/v1/backups/summary")).andExpect(status().isOk()));
        assertThat(summary.get("lastBackupStatus").asText()).isEqualTo("FAILED");
        assertThat(summary.get("retentionDays").asInt()).isEqualTo(21);
        assertThat(summary.get("storageUsedBytes").asLong()).isGreaterThanOrEqualTo(15);
        assertThat(body(call(getJson("/api/v1/backups?type=SAFETY"))).get("totalItems").asLong()).isPositive();

        signInAs("SALES");
        call(postJson("/api/v1/backups", null)).andExpect(status().isForbidden());
    }

    // ---- edge cases added for FR-58.1 to FR-58.6, SEC and BR-09 ----

    @Test
    void backupEndpointsNeedReadPermission() throws Exception {
        signInAs("FIELD_TEAM");
        call(getJson("/api/v1/backups")).andExpect(status().isForbidden());
        call(getJson("/api/v1/backups/summary")).andExpect(status().isForbidden());
        call(getJson("/api/v1/backups/schedule")).andExpect(status().isForbidden());
        call(getJson("/api/v1/backups/{id}/download", 1L)).andExpect(status().isForbidden());
    }

    @Test
    void auditorCannotChangeSettingsScheduleOrRestore() throws Exception {
        signInAs("ADMIN");
        JsonNode general = body(call(getJson("/api/v1/settings/general")).andExpect(status().isOk()));

        signInAs("AUDITOR");
        call(putJson("/api/v1/settings/general", general)).andExpect(status().isForbidden());
        call(putJson("/api/v1/backups/schedule", Map.of("enabled", true, "time", "03:00", "retentionDays", 10,
            "storageLocation", "LOCAL", "notifyOnFailure", true))).andExpect(status().isForbidden());
        call(postJson("/api/v1/backups/{id}/restore", Map.of("password", "x", "confirmation", "RESTORE"), 1L))
            .andExpect(status().isForbidden());
    }

    @Test
    void unknownSettingsSectionIsNotFound() throws Exception {
        signInAs("ADMIN");
        call(getJson("/api/v1/settings/{section}", "nonsense")).andExpect(status().isNotFound());
    }

    @Test
    void settingsListHasTheMainSections() throws Exception {
        signInAs("ADMIN");
        JsonNode list = body(call(getJson("/api/v1/settings")).andExpect(status().isOk()));
        assertThat(list.isArray()).isTrue();
        Set<String> names = new HashSet<>();
        list.forEach(n -> names.add(n.get("section").asText()));
        assertThat(names).contains("general", "security");
    }

    @Test
    void backupsCanNeverBeDeleted() throws Exception {
        signInAs("ADMIN");
        call(delete("/api/v1/backups/{id}", 1L).with(csrf())).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void internalBackupEndpointRefusesANormalSession() throws Exception {
        signInAs("ADMIN");
        call(getJson("/api/v1/internal/backups/pending")).andExpect(status().isForbidden());
    }

    /** Calls an internal endpoint as the backup container (no session, X-Backup-Token). */
    private Internal internal(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request) throws Exception {
        return new Internal(mvc.perform(request.header("X-Backup-Token", TOKEN)));
    }

    private final class Internal {
        private final ResultActions actions;

        Internal(ResultActions actions) {
            this.actions = actions;
        }

        Internal andExpect(org.springframework.test.web.servlet.ResultMatcher matcher) throws Exception {
            actions.andExpect(matcher);
            return this;
        }

        JsonNode andReturnBody() throws Exception {
            return body(actions);
        }
    }
}
