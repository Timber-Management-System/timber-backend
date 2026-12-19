package lk.timbertrack.sales.fr35_customers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lk.timbertrack.support.ApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

class CustomerIntegrationTest extends ApiTestBase {

    private static final String CUSTOMERS = "/api/v1/sales/customers";

    private String tag;
    private String customerCode;

    @BeforeEach
    void setUp() {
        tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        customerCode = "CUS-" + tag;
    }

    @Test
    void createListGetUpdateCustomerAndEnforceOptimisticLockingAndBr09() throws Exception {
        // FIELD_TEAM does not have CUSTOMERS_SALES permissions
        signInAs("FIELD_TEAM");
        call(getJson(CUSTOMERS)).andExpect(status().isForbidden());

        // SALES officer creates a new customer
        signInAs("SALES");
        Map<String, Object> createPayload = new LinkedHashMap<>();
        createPayload.put("customerCode", customerCode);
        createPayload.put("name", "Kandy Timber Mills " + tag);
        createPayload.put("type", "Wholesale");
        createPayload.put("creditLimit", new BigDecimal("500000"));
        createPayload.put("paymentTermsDays", 30);
        createPayload.put("onHold", false);
        createPayload.put("contactName", "Kasun Silva");
        createPayload.put("email", "kasun-" + tag.toLowerCase() + "@test.local");
        createPayload.put("phone", "0779876543");
        createPayload.put("address", "No. 25, Peradeniya Road, Kandy");

        JsonNode created = body(call(postJson(CUSTOMERS, createPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerCode").value(customerCode))
                .andExpect(jsonPath("$.name").value("Kandy Timber Mills " + tag))
                .andExpect(jsonPath("$.version").value(0)));

        String id = created.get("id").asText();

        // Get single customer
        call(getJson(CUSTOMERS + "/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerCode").value(customerCode))
                .andExpect(jsonPath("$.contactName").value("Kasun Silva"));

        // List & search customers
        JsonNode list = body(call(getJson(CUSTOMERS + "?q=" + customerCode))
                .andExpect(status().isOk()));
        assertThat(list.get("items")).isNotEmpty();
        assertThat(list.get("items").get(0).get("customerCode").asText()).isEqualTo(customerCode);

        // Update customer with valid version (0 -> 1)
        String updateJson = """
                {
                  "name": "Kandy Timber Exports %s",
                  "creditLimit": 750000,
                  "version": 0
                }
                """.formatted(tag);

        call(put(CUSTOMERS + "/{id}", id)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Kandy Timber Exports " + tag))
                .andExpect(jsonPath("$.version").value(1));

        // Stale version update must fail with 409 VERSION_CONFLICT
        call(put(CUSTOMERS + "/{id}", id)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateJson))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VERSION_CONFLICT"));

        // BR-09: DELETE endpoint must not exist on core customer records
        call(delete(CUSTOMERS + "/{id}", id).with(csrf()))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void uploadListDownloadAndValidateCustomerDocuments() throws Exception {
        signInAs("SALES");

        Long customerId = jdbc.queryForObject("""
                INSERT INTO sales.customers (customer_code, name, type, credit_limit, payment_terms_days, contact_name, email, phone)
                VALUES (?, ?, 'Contractor', 250000, 30, 'Ruwan Fernando', ?, '0712223344')
                RETURNING id
                """, Long.class, customerCode, "Southern Builders " + tag, "ruwan-" + tag.toLowerCase() + "@test.local");

        // Reject unsupported file type (VALIDATION_FAILED -> 400 Bad Request)
        MockMultipartFile invalidFile = new MockMultipartFile(
                "file",
                "script.exe",
                "application/octet-stream",
                "fake-binary".getBytes(StandardCharsets.UTF_8));

        call(multipart(CUSTOMERS + "/{customerId}/documents", customerId)
                .file(invalidFile)
                .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        // Upload valid PDF document
        byte[] pdfBytes = "%PDF-1.4 sample tax certificate".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile validPdf = new MockMultipartFile(
                "file",
                "vat-certificate.pdf",
                "application/pdf",
                pdfBytes);

        JsonNode uploaded = body(call(multipart(CUSTOMERS + "/{customerId}/documents", customerId)
                .file(validPdf)
                .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fileName").value("vat-certificate.pdf"))
                .andExpect(jsonPath("$.contentType").value("application/pdf"))
                .andExpect(jsonPath("$.fileSize").value(pdfBytes.length)));

        String docId = uploaded.get("id").asText();

        // List documents for customer
        call(getJson(CUSTOMERS + "/{customerId}/documents", customerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(Long.parseLong(docId)))
                .andExpect(jsonPath("$[0].fileName").value("vat-certificate.pdf"));

        // Download document and verify binary content
        call(getJson(CUSTOMERS + "/{customerId}/documents/{docId}/download", customerId, docId))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(content().bytes(pdfBytes));

        // Non-existent customer returns 404
        call(getJson(CUSTOMERS + "/999999999/documents"))
                .andExpect(status().isNotFound());
    }
}
