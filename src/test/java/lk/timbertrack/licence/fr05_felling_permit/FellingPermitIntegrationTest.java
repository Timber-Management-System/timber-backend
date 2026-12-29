package lk.timbertrack.licence.fr05_felling_permit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.licence.fr05_felling_permit.service.FellingPermitService;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class FellingPermitIntegrationTest extends ApiTestBase {

    private static final String BASE = "/api/v1/licence-permit/felling-permits";

    @Autowired
    FellingPermitService permits;

    private String tag;
    private String licenceNo;
    private String siteName;
    private String teak;
    private String hora;
    private String ebony;

    @BeforeEach
    void data() throws Exception {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        LocalDate today = CompanyClock.today();
        signInAs("COMPLIANCE");
        licenceNo = "LIC-FP" + tag;
        call(postJson("/api/v1/licence-permit/licences", Map.of("licenceNumber", licenceNo, "licenceType", "TIMBER_DEALER",
                "issuingAuthority", "Forest Department", "issueDate", today.minusMonths(1).toString(),
                "expiryDate", today.plusMonths(6).toString()))).andExpect(status().isCreated());
        siteName = "Ratnapura " + tag;
        Long site = jdbc.queryForObject("INSERT INTO site.sites (site_code, name) VALUES (?, ?) RETURNING id", Long.class, "S-" + tag, siteName);
        jdbc.update("INSERT INTO site.lots (site_id, lot_no) VALUES (?, 'Lot 1'), (?, 'Lot 2')", site, site);
        teak = "Teak " + tag;
        hora = "Hora " + tag;
        ebony = "Ebony " + tag;
        jdbc.update("INSERT INTO admin.species (code, common_name, is_protected) VALUES (?, ?, false), (?, ?, false), (?, ?, true)",
                "TK" + tag, teak, "HR" + tag, hora, "EB" + tag, ebony);
    }

    private Map<String, Object> permit(String permitNo, List<String> species, Object quotaM3, LocalDate until, boolean draft) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("permitNo", permitNo);
        m.put("licenceNo", licenceNo);
        m.put("issuedBy", "Forest Department");
        m.put("validFrom", CompanyClock.today().toString());
        m.put("validUntil", until.toString());
        m.put("site", siteName);
        m.put("lots", List.of("Lot 1", "Lot 2"));
        m.put("species", species);
        m.put("quotaType", "VOLUME");
        m.put("quotaM3", quotaM3);
        m.put("speciesQuotas", List.of());
        m.put("notes", "");
        m.put("draft", draft);
        return m;
    }

    @Test
    void recordApproveAmendSuspendReinstate() throws Exception {
        LocalDate today = CompanyClock.today();
        long maker = signInAs("COMPLIANCE");
        String no = "fp-" + tag;

        JsonNode options = body(call(getJson(BASE + "/form-options")).andExpect(status().isOk()));
        assertThat(options.get("licences").findValuesAsText("licenceNo")).contains(licenceNo);
        assertThat(json.convertValue(options.get("species"), List.class)).contains(teak).doesNotContain(ebony);
        assertThat(json.convertValue(options.get("protectedSpecies"), List.class)).contains(ebony);
        assertThat(options.get("volumeMethod").asText()).isIn("SMALIAN", "HUBER", "NEWTON");

        JsonNode draft = body(call(postJson(BASE, permit(no, List.of(teak), 100, today.plusMonths(3), true))).andExpect(status().isCreated()));
        String id = draft.get("id").asText();
        assertThat(draft.get("status").asText()).isEqualTo("DRAFT");
        assertThat(draft.get("permitNo").asText()).isEqualTo(no.toUpperCase());
        assertThat(draft.get("lots").size()).isEqualTo(2);

        call(postJson(BASE, permit(no, List.of(teak), 100, today.plusMonths(3), true)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DUPLICATE_PERMIT_NO"));
        call(putJson(BASE + "/{id}", permit(no, List.of(teak), 100, today.plusYears(1), false), id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("LICENCE_ENDS_BEFORE_PERMIT"));
        call(putJson(BASE + "/{id}", permit(no, List.of(teak, ebony), 100, today.plusMonths(3), false), id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("SPECIES_PROTECTED"));
        // BR-02: the refusal is kept, although the request itself was rolled back.
        assertThat(jdbc.queryForObject("SELECT count(*) FROM site.protected_attempts a JOIN admin.species s ON s.id = a.species_id "
                + "WHERE s.common_name = ? AND a.source = 'FELLING_PERMIT'", Integer.class, ebony)).isEqualTo(1);

        Map<String, Object> send = permit(no, List.of(teak, hora), 100, today.plusMonths(3), false);
        send.put("speciesQuotas", List.of(Map.of("species", teak, "quotaM3", 60), Map.of("species", hora, "quotaM3", 30)));
        call(putJson(BASE + "/{id}", send, id)).andExpect(status().isBadRequest()); // 60 + 30 is not 100
        send.put("speciesQuotas", List.of(Map.of("species", teak, "quotaM3", 60), Map.of("species", hora, "quotaM3", 40)));
        JsonNode pending = body(call(putJson(BASE + "/{id}", send, id)).andExpect(status().isOk()));
        assertThat(pending.get("status").asText()).isEqualTo("PENDING");
        assertThat(pending.get("speciesQuotas").size()).isEqualTo(2);
        call(putJson(BASE + "/{id}", permit(no, List.of(teak), 100, today.plusMonths(3), true), id))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NOT_EDITABLE"));

        // BR-07: the recorder cannot approve.
        call(postJson(BASE + "/{id}/approve", Map.of(), id))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("SELF_APPROVAL_NOT_ALLOWED"));
        long checker = signInAs("COMPLIANCE");
        assertThat(checker).isNotEqualTo(maker);
        JsonNode active = body(call(postJson(BASE + "/{id}/approve", Map.of("reason", "Checked against the FD letter"), id))
                .andExpect(status().isOk()));
        assertThat(active.get("status").asText()).isEqualTo("ACTIVE");
        assertThat(active.get("approvedBy").asLong()).isEqualTo(checker);
        call(postJson(BASE + "/{id}/approve", Map.of(), id))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ALREADY_DECIDED"));

        // Quota amendment: never below what is felled, reason of 10+ characters.
        Long permitId = Long.valueOf(id);
        jdbc.update("INSERT INTO licence.felling_entries (permit_id, volume_m3, felled_on, status) VALUES (?, 25.5, ?, 'APPROVED')",
                permitId, today);
        Map<String, Object> amend = new LinkedHashMap<>();
        amend.put("newQuotaM3", 20);
        amend.put("effectiveFrom", today.toString());
        amend.put("authorityRef", "FD/2026/114");
        amend.put("reason", "short");
        call(postJson(BASE + "/{id}/amendments", amend, id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("REASON_REQUIRED"));
        amend.put("reason", "Re-survey found fewer mature trees");
        call(postJson(BASE + "/{id}/amendments", amend, id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("QUOTA_BELOW_USED"));
        amend.put("newQuotaM3", 120);
        JsonNode amended = body(call(postJson(BASE + "/{id}/amendments", amend, id)).andExpect(status().isOk()));
        assertThat(amended.get("quotaM3").decimalValue()).isEqualByComparingTo("120");
        assertThat(amended.get("usedM3").decimalValue()).isEqualByComparingTo("25.5");
        JsonNode amendment = amended.get("amendments").get(0);
        assertThat(amendment.get("fromM3").decimalValue()).isEqualByComparingTo("100");
        assertThat(amendment.get("toM3").decimalValue()).isEqualByComparingTo("120");
        assertThat(amendment.get("authorityRef").asText()).isEqualTo("FD/2026/114");

        call(postJson(BASE + "/{id}/suspend", Map.of("reason", "x"), id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("REASON_REQUIRED"));
        JsonNode suspended = body(call(postJson(BASE + "/{id}/suspend", Map.of("reason", "Boundary dispute raised by GN"), id))
                .andExpect(status().isOk()));
        assertThat(suspended.get("status").asText()).isEqualTo("SUSPENDED");
        assertThatThrownBy(() -> permits.requireActiveOn(permitId, today)).isInstanceOf(BusinessRuleViolation.class);
        JsonNode reinstated = body(call(postJson(BASE + "/{id}/reinstate", Map.of("reason", "Dispute settled by the DS"), id))
                .andExpect(status().isOk()));
        assertThat(reinstated.get("status").asText()).isEqualTo("ACTIVE");
        assertThat(permits.requireActiveOn(permitId, today).permitNo()).isEqualTo(no.toUpperCase());

        JsonNode page = body(call(getJson(BASE + "?q={no}&status=ACTIVE", no)).andExpect(status().isOk()));
        assertThat(page.get("totalItems").asLong()).isEqualTo(1);
        Integer audits = jdbc.queryForObject("SELECT count(*) FROM admin.audit_log WHERE entity_type = 'licence.felling_permits' AND entity_id = ?",
                Integer.class, permitId);
        assertThat(audits).isGreaterThanOrEqualTo(6); // create, update, approve, amend, suspend, reinstate
    }

    @Test
    void rejectNeedsAReasonAndExpiredLicencesAreBlocked() throws Exception {
        LocalDate today = CompanyClock.today();
        signInAs("COMPLIANCE");
        String id = body(call(postJson(BASE, permit("FP-R" + tag, List.of(teak), 50, today.plusMonths(1), false)))
                .andExpect(status().isCreated())).get("id").asText();
        signInAs("COMPLIANCE");
        call(postJson(BASE + "/{id}/reject", Map.of("reason", ""), id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("REASON_REQUIRED"));
        JsonNode rejected = body(call(postJson(BASE + "/{id}/reject", Map.of("reason", "Lots don't match the survey"), id))
                .andExpect(status().isOk()));
        assertThat(rejected.get("status").asText()).isEqualTo("REJECTED");
        assertThat(rejected.get("decisionReason").asText()).isEqualTo("Lots don't match the survey");

        jdbc.update("UPDATE licence.company_licences SET expires_on = ?, issued_on = ? WHERE licence_no = ?",
                today.minusDays(1), today.minusYears(1), licenceNo);
        call(postJson(BASE, permit("FP-X" + tag, List.of(teak), 50, today.plusDays(10), false)))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("LICENCE_EXPIRED"));
    }

    @Test
    void lapsedPermitsExpireAndReadersCannotRecord() throws Exception {
        LocalDate today = CompanyClock.today();
        signInAs("COMPLIANCE");
        String id = body(call(postJson(BASE, permit("FP-E" + tag, List.of(teak), 10, today.plusDays(5), false)))
                .andExpect(status().isCreated())).get("id").asText();
        jdbc.update("UPDATE licence.felling_permits SET status = 'ACTIVE', valid_from = ?, issued_on = ?, expires_on = ? WHERE id = ?",
                today.minusDays(30), today.minusDays(30), today.minusDays(1), Long.valueOf(id));
        assertThat(permits.expireLapsed()).isGreaterThanOrEqualTo(1);
        assertThat(body(call(getJson(BASE + "/{id}", id))).get("status").asText()).isEqualTo("EXPIRED");

        signInAs("AUDITOR");
        call(getJson(BASE + "/{id}", id)).andExpect(status().isOk());
        call(postJson(BASE, permit("FP-A" + tag, List.of(teak), 10, today.plusDays(5), true)))
                .andExpect(status().isForbidden());
        call(getJson(BASE + "/999999999")).andExpect(status().isNotFound());
    }
}
