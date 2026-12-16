package lk.timbertrack.licence.fr04_company_licence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.licence.fr04_company_licence.service.CompanyLicenceService;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;

class CompanyLicenceIntegrationTest extends ApiTestBase {

    @Autowired
    CompanyLicenceService licences;

    static Map<String, Object> licence(String number, LocalDate issue, LocalDate expiry) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("licenceNumber", number);
        m.put("licenceType", "SAWMILL");
        m.put("issuingAuthority", "Forest Department");
        m.put("issueDate", issue.toString());
        m.put("expiryDate", expiry.toString());
        m.put("remarks", "");
        return m;
    }

    private static String number() {
        return "LIC-T" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    @Test
    void registerCorrectRenewWithHistory() throws Exception {
        signInAs("COMPLIANCE");
        LocalDate today = CompanyClock.today();
        String no = number();
        JsonNode created = body(call(postJson("/api/v1/licence-permit/licences", licence(no, today.minusYears(1), today.plusDays(10))))
                .andExpect(status().isCreated()));
        String id = created.get("id").asText();
        assertThat(created.get("status").asText()).isEqualTo("expiring-soon");
        assertThat(created.get("daysLeft").asLong()).isEqualTo(10);
        assertThat(created.get("history").get(0).get("kind").asText()).isEqualTo("CREATED");

        call(postJson("/api/v1/licence-permit/licences", licence(no.toLowerCase(), today, today.plusYears(1))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DUPLICATE_LICENCE"));
        call(postJson("/api/v1/licence-permit/licences", licence(number(), today, today)))
                .andExpect(status().isBadRequest());

        Map<String, Object> fix = licence(no, today.minusYears(1), today.plusDays(10));
        fix.put("issuingAuthority", "Divisional Secretariat");
        call(putJson("/api/v1/licence-permit/licences/{id}", fix, id)).andExpect(status().isBadRequest()); // no reason
        fix.put("reason", "Typo in the authority");
        JsonNode corrected = body(call(putJson("/api/v1/licence-permit/licences/{id}", fix, id)).andExpect(status().isOk()));
        JsonNode change = corrected.get("history").get(1);
        assertThat(change.get("kind").asText()).isEqualTo("CORRECTED");
        assertThat(change.get("reason").asText()).isEqualTo("Typo in the authority");
        assertThat(change.get("changes").get(0).get("field").asText()).isEqualTo("issuingAuthority");
        assertThat(change.get("changes").get(0).get("to").asText()).isEqualTo("Divisional Secretariat");
        call(putJson("/api/v1/licence-permit/licences/{id}", fix, id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("NO_CHANGES"));

        call(postJson("/api/v1/licence-permit/licences/{id}/renew", Map.of("issueDate", today.toString(),
                "expiryDate", today.plusDays(5).toString()), id))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("RENEWAL_NOT_LATER"));
        JsonNode renewed = body(call(postJson("/api/v1/licence-permit/licences/{id}/renew", Map.of("issueDate", today.toString(),
                "expiryDate", today.plusYears(1).toString(), "reason", "Annual renewal"), id)).andExpect(status().isOk()));
        assertThat(renewed.get("status").asText()).isEqualTo("active");
        assertThat(renewed.get("history").get(2).get("kind").asText()).isEqualTo("RENEWED");
        assertThat(renewed.get("history").get(2).get("changes").get(1).get("from").asText()).isEqualTo(today.plusDays(10).toString());

        JsonNode filtered = body(call(getJson("/api/v1/licence-permit/licences?q={no}&status=active", no)));
        assertThat(filtered.get("totalItems").asLong()).isEqualTo(1);
        call(getJson("/api/v1/licence-permit/licences/summary")).andExpect(status().isOk());
        call(getJson("/api/v1/licence-permit/licences/999999999"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("LICENCE_NOT_FOUND"));
    }

    @Test
    void documentsAreCheckedAndKeptInTheHistory() throws Exception {
        signInAs("COMPLIANCE");
        LocalDate today = CompanyClock.today();
        String id = body(call(postJson("/api/v1/licence-permit/licences", licence(number(), today, today.plusYears(2))))).get("id").asText();

        byte[] pdf = ("%PDF-1.4\n" + UUID.randomUUID() + "\n%%EOF").getBytes();
        JsonNode withDoc = body(call(multipart("/api/v1/licence-permit/licences/{id}/documents", id)
                .file(new MockMultipartFile("file", "licence.pdf", "application/pdf", pdf))).andExpect(status().isOk()));
        assertThat(withDoc.get("documents").get(0).get("fileName").asText()).isEqualTo("licence.pdf");
        assertThat(withDoc.get("history").get(1).get("fileName").asText()).isEqualTo("licence.pdf");

        call(multipart("/api/v1/licence-permit/licences/{id}/documents", id)
                .file(new MockMultipartFile("file", "big.pdf", "application/pdf", new byte[6 * 1024 * 1024])))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_FILE"));
    }

    @Test
    void otherModulesCheckBr06ThroughTheService() throws Exception {
        signInAs("COMPLIANCE");
        LocalDate today = CompanyClock.today();
        long id = body(call(postJson("/api/v1/licence-permit/licences", licence(number(), today.minusYears(1), today.plusDays(30)))))
                .get("id").asLong();
        assertThat(licences.requireValidFor(id, today.plusDays(30)).id()).isEqualTo(id);
        try {
            licences.requireValidFor(id, today.plusDays(31));
            throw new AssertionError("expected PERMIT_NOT_VALID");
        } catch (BusinessRuleViolation expected) {
            assertThat(expected.getMessage()).contains("expires before");
        }

        signInAs("SALES");
        call(getJson("/api/v1/licence-permit/licences")).andExpect(status().isForbidden());
    }
}
