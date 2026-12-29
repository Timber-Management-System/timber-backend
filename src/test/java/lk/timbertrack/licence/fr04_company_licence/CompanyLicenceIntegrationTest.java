package lk.timbertrack.licence.fr04_company_licence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.springframework.test.web.servlet.MvcResult;
import lk.timbertrack.core.security.AppUserDetails;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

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
                JsonNode created = body(call(postJson("/api/v1/licence-permit/licences",
                                licence(no, today.minusYears(1), today.plusDays(10))))
                                .andExpect(status().isCreated()));
                String id = created.get("id").asText();
                assertThat(created.get("status").asText()).isEqualTo("expiring-soon");
                assertThat(created.get("daysLeft").asLong()).isEqualTo(10);
                assertThat(created.get("history").get(0).get("kind").asText()).isEqualTo("CREATED");

                call(postJson("/api/v1/licence-permit/licences", licence(no.toLowerCase(), today, today.plusYears(1))))
                                .andExpect(status().isConflict())
                                .andExpect(jsonPath("$.code").value("DUPLICATE_LICENCE"));
                call(postJson("/api/v1/licence-permit/licences", licence(number(), today, today)))
                                .andExpect(status().isBadRequest());
                Map<String, Object> fix = licence(no, today.minusYears(1), today.plusDays(10));
                fix.put("issuingAuthority", "Divisional Secretariat");
                call(putJson("/api/v1/licence-permit/licences/{id}", fix, id)).andExpect(status().isBadRequest()); // no
                                                                                                                   // reason
                fix.put("reason", "Typo in the authority");
                JsonNode corrected = body(call(putJson("/api/v1/licence-permit/licences/{id}", fix, id))
                                .andExpect(status().isOk()));
                JsonNode change = corrected.get("history").get(1);
                assertThat(change.get("kind").asText()).isEqualTo("CORRECTED");
                assertThat(change.get("reason").asText()).isEqualTo("Typo in the authority");
                assertThat(change.get("changes").get(0).get("field").asText()).isEqualTo("issuingAuthority");
                assertThat(change.get("changes").get(0).get("to").asText()).isEqualTo("Divisional Secretariat");
                call(putJson("/api/v1/licence-permit/licences/{id}", fix, id))
                                .andExpect(status().isUnprocessableEntity())
                                .andExpect(jsonPath("$.code").value("NO_CHANGES"));

                call(postJson("/api/v1/licence-permit/licences/{id}/renew", Map.of("issueDate", today.toString(),
                                "expiryDate", today.plusDays(5).toString()), id))
                                .andExpect(status().isUnprocessableEntity())
                                .andExpect(jsonPath("$.code").value("RENEWAL_NOT_LATER"));
                JsonNode renewed = body(call(postJson("/api/v1/licence-permit/licences/{id}/renew",
                                Map.of("issueDate", today.toString(),
                                                "expiryDate", today.plusYears(1).toString(), "reason",
                                                "Annual renewal"),
                                id)).andExpect(status().isOk()));
                assertThat(renewed.get("status").asText()).isEqualTo("active");
                assertThat(renewed.get("history").get(2).get("kind").asText()).isEqualTo("RENEWED");
                assertThat(renewed.get("history").get(2).get("changes").get(1).get("from").asText())
                                .isEqualTo(today.plusDays(10).toString());

                JsonNode filtered = body(call(getJson("/api/v1/licence-permit/licences?q={no}&status=active", no)));
                assertThat(filtered.get("totalItems").asLong()).isEqualTo(1);
                call(getJson("/api/v1/licence-permit/licences/summary")).andExpect(status().isOk());
                call(getJson("/api/v1/licence-permit/licences/999999999"))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.code").value("LICENCE_NOT_FOUND"));
        }

        @Test
        void documentsAreCheckedAndKeptInTheHistory() throws Exception {
                signInAs("COMPLIANCE");
                LocalDate today = CompanyClock.today();
                String id = body(call(postJson("/api/v1/licence-permit/licences",
                                licence(number(), today, today.plusYears(2))))).get("id").asText();

                byte[] pdf = ("%PDF-1.4\n" + UUID.randomUUID() + "\n%%EOF").getBytes();
                JsonNode withDoc = body(call(multipart("/api/v1/licence-permit/licences/{id}/documents", id)
                                .file(new MockMultipartFile("file", "licence.pdf", "application/pdf", pdf)))
                                .andExpect(status().isOk()));
                assertThat(withDoc.get("documents").get(0).get("fileName").asText()).isEqualTo("licence.pdf");
                assertThat(withDoc.get("history").get(1).get("fileName").asText()).isEqualTo("licence.pdf");

                call(multipart("/api/v1/licence-permit/licences/{id}/documents", id)
                                .file(new MockMultipartFile("file", "big.pdf", "application/pdf",
                                                new byte[6 * 1024 * 1024])))
                                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_FILE"));
        }

        @Test
        void otherModulesCheckBr06ThroughTheService() throws Exception {
                signInAs("COMPLIANCE");
                LocalDate today = CompanyClock.today();
                long id = body(call(postJson("/api/v1/licence-permit/licences",
                                licence(number(), today.minusYears(1), today.plusDays(30)))))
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

        @Test
        void rejectsStaleLicenceVersion() throws Exception {
                signInAs("COMPLIANCE");

                LocalDate today = CompanyClock.today();
                String no = number();

                // 1. Register a new company licence.
                JsonNode created = body(call(postJson(
                                "/api/v1/licence-permit/licences",
                                licence(no, today, today.plusYears(1))))
                                .andExpect(status().isCreated()));

                String id = created.get("id").asText();
                long originalVersion = created.get("version").asLong();

                assertThat(originalVersion).isZero();

                // 2. Correct the licence using the current version.
                Map<String, Object> correction = licence(
                                no, today, today.plusYears(1));

                correction.put("issuingAuthority", "Divisional Secretariat");
                correction.put("reason", "Correct issuing authority");
                correction.put("version", originalVersion);

                JsonNode corrected = body(call(putJson(
                                "/api/v1/licence-permit/licences/{id}",
                                correction, id))
                                .andExpect(status().isOk()));

                long currentVersion = corrected.get("version").asLong();

                assertThat(currentVersion)
                                .isEqualTo(originalVersion + 1);

                // 3. Attempt another correction using the old version.
                Map<String, Object> staleCorrection = licence(
                                no, today, today.plusYears(1));

                staleCorrection.put("issuingAuthority", "Another Authority");
                staleCorrection.put("reason", "Stale version correction");
                staleCorrection.put("version", originalVersion);

                call(putJson(
                                "/api/v1/licence-permit/licences/{id}",
                                staleCorrection, id))
                                .andExpect(status().isConflict())
                                .andExpect(jsonPath("$.code")
                                                .value("VERSION_CONFLICT"));

                // 4. Verify that the rejected request changed nothing.
                JsonNode unchanged = body(call(getJson(
                                "/api/v1/licence-permit/licences/{id}", id))
                                .andExpect(status().isOk()));

                assertThat(unchanged.get("issuingAuthority").asText())
                                .isEqualTo("Divisional Secretariat");

                assertThat(unchanged.get("version").asLong())
                                .isEqualTo(currentVersion);

                assertThat(unchanged.get("history"))
                                .isEqualTo(corrected.get("history"));

                assertThat(unchanged.get("updatedAt"))
                                .isEqualTo(corrected.get("updatedAt"));
        }

        @Test
        void rejectsMissingRequiredFields() throws Exception {
                signInAs("COMPLIANCE");

                LocalDate today = CompanyClock.today();

                Map<String, Object> invalidLicence = licence(
                                number(), today, today.plusYears(1));

                invalidLicence.put("licenceNumber", "");
                invalidLicence.put("licenceType", "");
                invalidLicence.put("issuingAuthority", "");
                invalidLicence.remove("issueDate");
                invalidLicence.remove("expiryDate");

                JsonNode response = body(call(postJson(
                                "/api/v1/licence-permit/licences",
                                invalidLicence))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code")
                                                .value("VALIDATION_FAILED"))
                                .andExpect(jsonPath("$.fieldErrors")
                                                .isArray()));

                JsonNode fieldErrors = response.get("fieldErrors");

                assertThat(fieldErrors)
                                .extracting(error -> error.get("field").asText())
                                .contains(
                                                "licenceNumber",
                                                "licenceType",
                                                "issuingAuthority",
                                                "issueDate",
                                                "expiryDate");
        }

        @Test
        void rejectsEmptyDocument() throws Exception {
                signInAs("COMPLIANCE");

                LocalDate today = CompanyClock.today();

                // Register a new company licence.
                JsonNode created = body(call(postJson(
                                "/api/v1/licence-permit/licences",
                                licence(number(), today, today.plusYears(1))))
                                .andExpect(status().isCreated()));

                String id = created.get("id").asText();

                // Attempt to upload an empty PDF document.
                MockMultipartFile emptyFile = new MockMultipartFile(
                                "file",
                                "empty.pdf",
                                "application/pdf",
                                new byte[0]);

                call(multipart(
                                "/api/v1/licence-permit/licences/{id}/documents",
                                id).file(emptyFile))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.code")
                                                .value("INVALID_FILE"));

                // Verify that the licence record remains unchanged.
                JsonNode unchanged = body(call(getJson(
                                "/api/v1/licence-permit/licences/{id}", id))
                                .andExpect(status().isOk()));

                assertThat(unchanged.get("documents"))
                                .isEqualTo(created.get("documents"));

                assertThat(unchanged.get("history"))
                                .isEqualTo(created.get("history"));

                assertThat(unchanged.get("version").asLong())
                                .isEqualTo(created.get("version").asLong());
        }

        @Test
        void rejectsUnsupportedDocumentType() throws Exception {
                signInAs("COMPLIANCE");

                LocalDate today = CompanyClock.today();

                JsonNode created = body(call(postJson(
                                "/api/v1/licence-permit/licences",
                                licence(number(), today, today.plusYears(1))))
                                .andExpect(status().isCreated()));

                String id = created.get("id").asText();

                MockMultipartFile invalidFile = new MockMultipartFile(
                                "file",
                                "invalid-document.txt",
                                "text/plain",
                                "Unsupported document content".getBytes(
                                                java.nio.charset.StandardCharsets.UTF_8));

                call(multipart(
                                "/api/v1/licence-permit/licences/{id}/documents",
                                id).file(invalidFile))
                                .andExpect(status().isUnsupportedMediaType())
                                .andExpect(jsonPath("$.code")
                                                .value("FILE_TYPE_NOT_ALLOWED"));

                JsonNode unchanged = body(call(getJson(
                                "/api/v1/licence-permit/licences/{id}", id))
                                .andExpect(status().isOk()));

                assertThat(unchanged.get("documents"))
                                .isEqualTo(created.get("documents"));

                assertThat(unchanged.get("history"))
                                .isEqualTo(created.get("history"));

                assertThat(unchanged.get("version").asLong())
                                .isEqualTo(created.get("version").asLong());
        }

        @Test
        void calculatesLicenceExpiryStatusAtBoundaries() throws Exception {
                signInAs("COMPLIANCE");

                LocalDate today = CompanyClock.today();
                LocalDate issueDate = today.minusYears(1);

                long[] offsets = { -1, 0, 30, 31 };

                String[] expectedStatuses = {
                                "expired",
                                "expiring-soon",
                                "expiring-soon",
                                "active"
                };

                for (int i = 0; i < offsets.length; i++) {

                        LocalDate expiryDate = today.plusDays(offsets[i]);

                        JsonNode created = body(call(postJson(
                                        "/api/v1/licence-permit/licences",
                                        licence(number(), issueDate, expiryDate)))
                                        .andExpect(status().isCreated()));

                        assertThat(created.get("status").asText())
                                        .as("Status for expiry offset %s", offsets[i])
                                        .isEqualTo(expectedStatuses[i]);

                        assertThat(created.get("daysLeft").asLong())
                                        .as("Days left for expiry offset %s", offsets[i])
                                        .isEqualTo(offsets[i]);

                        String id = created.get("id").asText();

                        JsonNode retrieved = body(call(getJson(
                                        "/api/v1/licence-permit/licences/{id}", id))
                                        .andExpect(status().isOk()));

                        assertThat(retrieved.get("status").asText())
                                        .isEqualTo(expectedStatuses[i]);

                        assertThat(retrieved.get("daysLeft").asLong())
                                        .isEqualTo(offsets[i]);
                }
        }

        @Test
        void calculatesLicenceSummaryCountsCorrectly() throws Exception {
                signInAs("COMPLIANCE");

                LocalDate today = CompanyClock.today();
                LocalDate issueDate = today.minusYears(1);

                String summaryUrl = "/api/v1/licence-permit/licences/summary";

                // Get summary before creating new licences
                JsonNode before = body(call(getJson(summaryUrl))
                                .andExpect(status().isOk()));

                long totalBefore = before.get("total").asLong();
                long activeBefore = before.get("active").asLong();
                long expiringBefore = before.get("expiringSoon").asLong();
                long expiredBefore = before.get("expired").asLong();

                // Create four licences with different expiry dates
                long[] offsets = { -1, 0, 30, 31 };

                for (long offset : offsets) {

                        call(postJson(
                                        "/api/v1/licence-permit/licences",
                                        licence(
                                                        number(),
                                                        issueDate,
                                                        today.plusDays(offset))))
                                        .andExpect(status().isCreated());
                }

                // Get updated summary
                JsonNode after = body(call(getJson(summaryUrl))
                                .andExpect(status().isOk()));

                // Verify total licence count
                assertThat(after.get("total").asLong())
                                .isEqualTo(totalBefore + 4);

                // Verify active licence count
                assertThat(after.get("active").asLong())
                                .isEqualTo(activeBefore + 1);

                // Verify expiring-soon licence count
                assertThat(after.get("expiringSoon").asLong())
                                .isEqualTo(expiringBefore + 2);

                // Verify expired licence count
                assertThat(after.get("expired").asLong())
                                .isEqualTo(expiredBefore + 1);
        }

        @Test
        void retrievesUploadedDocumentMetadataCorrectly() throws Exception {
                signInAs("COMPLIANCE");

                LocalDate today = CompanyClock.today();

                // Register a new licence
                JsonNode created = body(call(postJson(
                                "/api/v1/licence-permit/licences",
                                licence(number(), today, today.plusYears(1))))
                                .andExpect(status().isCreated()));

                String id = created.get("id").asText();
                long originalVersion = created.get("version").asLong();

                String documentsUrl = "/api/v1/licence-permit/licences/{id}/documents";

                // Verify that there are no documents initially
                JsonNode before = body(call(getJson(documentsUrl, id))
                                .andExpect(status().isOk()));

                assertThat(before.isArray()).isTrue();
                assertThat(before.size()).isZero();

                // Prepare a PDF test fixture
                byte[] pdf = ("%PDF-1.4\n" + UUID.randomUUID()
                                + "\n%%EOF").getBytes(
                                                java.nio.charset.StandardCharsets.UTF_8);

                MockMultipartFile file = new MockMultipartFile(
                                "file",
                                "company-licence.pdf",
                                "application/pdf",
                                pdf);

                // Upload the document
                JsonNode uploaded = body(call(multipart(
                                documentsUrl, id).file(file))
                                .andExpect(status().isOk()));

                // Retrieve uploaded documents
                JsonNode documents = body(call(getJson(documentsUrl, id))
                                .andExpect(status().isOk()));

                assertThat(documents.isArray()).isTrue();
                assertThat(documents.size()).isEqualTo(1);

                JsonNode document = documents.get(0);

                // Verify document metadata
                assertThat(document.get("fileName").asText())
                                .isEqualTo("company-licence.pdf");

                assertThat(document.get("sizeBytes").asLong())
                                .isEqualTo(pdf.length);

                assertThat(document.path("id").asText())
                                .isNotBlank();

                assertThat(document.path("fileId").asText())
                                .isNotBlank();

                assertThat(document.path("uploadedAt").asText())
                                .isNotBlank();

                assertThat(document.path("uploadedBy").asText())
                                .isNotBlank();

                // Retrieve the complete licence
                JsonNode retrieved = body(call(getJson(
                                "/api/v1/licence-permit/licences/{id}", id))
                                .andExpect(status().isOk()));

                // Verify document consistency
                assertThat(retrieved.get("documents"))
                                .isEqualTo(documents);

                assertThat(uploaded.get("documents"))
                                .isEqualTo(documents);

                // Verify licence version
                assertThat(retrieved.get("version").asLong())
                                .isEqualTo(originalVersion + 1);

                // Verify audit history
                JsonNode history = retrieved.get("history");

                assertThat(history.size()).isEqualTo(2);

                assertThat(history.get(1).get("kind").asText())
                                .isEqualTo("DOCUMENT");

                assertThat(history.get(1).get("fileName").asText())
                                .isEqualTo("company-licence.pdf");
        }

        @Test
        void rejectsConcurrentCorrectionsUsingSameVersion() throws Exception {

                long officerA = signInAs("COMPLIANCE");
                long officerB = createUser("COMPLIANCE");

                LocalDate today = CompanyClock.today();
                String no = number();

                // Register a new licence
                JsonNode created = body(call(postJson(
                                "/api/v1/licence-permit/licences",
                                licence(no, today, today.plusYears(1))))
                                .andExpect(status().isCreated()));

                String id = created.get("id").asText();
                long version = created.get("version").asLong();

                // Load both officers independently
                String emailA = jdbc.queryForObject(
                                "SELECT email FROM auth.users WHERE id = ?",
                                String.class, officerA);

                String emailB = jdbc.queryForObject(
                                "SELECT email FROM auth.users WHERE id = ?",
                                String.class, officerB);

                AppUserDetails userA = (AppUserDetails) userDetails.loadUserByUsername(emailA);

                AppUserDetails userB = (AppUserDetails) userDetails.loadUserByUsername(emailB);

                // Officer A's correction
                Map<String, Object> correctionA = licence(no, today, today.plusYears(1));

                correctionA.put("issuingAuthority", "Authority A");
                correctionA.put("reason", "Correction by Officer A");
                correctionA.put("version", version);

                // Officer B's correction
                Map<String, Object> correctionB = licence(no, today, today.plusYears(1));

                correctionB.put("issuingAuthority", "Authority B");
                correctionB.put("reason", "Correction by Officer B");
                correctionB.put("version", version);

                String url = "/api/v1/licence-permit/licences/{id}";

                ExecutorService executor = Executors.newFixedThreadPool(2);

                CountDownLatch ready = new CountDownLatch(2);
                CountDownLatch start = new CountDownLatch(1);

                try {

                        Future<MvcResult> resultA = executor.submit(() -> {

                                ready.countDown();

                                if (!start.await(10, TimeUnit.SECONDS)) {
                                        throw new IllegalStateException(
                                                        "Concurrent test start timed out");
                                }

                                return mvc.perform(
                                                putJson(url, correctionA, id)
                                                                .with(user(userA))
                                                                .with(csrf()))
                                                .andReturn();
                        });

                        Future<MvcResult> resultB = executor.submit(() -> {

                                ready.countDown();

                                if (!start.await(10, TimeUnit.SECONDS)) {
                                        throw new IllegalStateException(
                                                        "Concurrent test start timed out");
                                }

                                return mvc.perform(
                                                putJson(url, correctionB, id)
                                                                .with(user(userB))
                                                                .with(csrf()))
                                                .andReturn();
                        });

                        assertThat(ready.await(10, TimeUnit.SECONDS))
                                        .isTrue();

                        // Release both requests
                        start.countDown();

                        MvcResult responseA = resultA.get(30, TimeUnit.SECONDS);

                        MvcResult responseB = resultB.get(30, TimeUnit.SECONDS);

                        int statusA = responseA.getResponse().getStatus();
                        int statusB = responseB.getResponse().getStatus();

                        // Exactly one request must succeed
                        assertThat(new int[] { statusA, statusB })
                                        .containsExactlyInAnyOrder(200, 409);

                        MvcResult rejected = statusA == 409 ? responseA : responseB;

                        assertThat(body(rejected).get("code").asText())
                                        .isEqualTo("VERSION_CONFLICT");

                        // Retrieve the final licence
                        JsonNode finalLicence = body(call(getJson(url, id))
                                        .andExpect(status().isOk()));

                        String expectedAuthority = statusA == 200 ? "Authority A" : "Authority B";

                        assertThat(finalLicence.get("issuingAuthority").asText())
                                        .isEqualTo(expectedAuthority);

                        assertThat(finalLicence.get("version").asLong())
                                        .isEqualTo(version + 1);

                        // Only one correction should exist
                        JsonNode history = finalLicence.get("history");

                        assertThat(history.size()).isEqualTo(2);

                        assertThat(history.get(1).get("kind").asText())
                                        .isEqualTo("CORRECTED");

                } finally {
                        start.countDown();
                        executor.shutdownNow();
                        executor.awaitTermination(10, TimeUnit.SECONDS);
                }
        }
}
