package lk.timbertrack.sales.fr35_customers.service;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.sales.fr35_customers.api.dto.CustomerDocumentResponse;
import lk.timbertrack.sales.fr35_customers.domain.Customer;
import lk.timbertrack.sales.fr35_customers.domain.CustomerDocument;
import lk.timbertrack.sales.fr35_customers.repository.CustomerDocumentRepository;
import lk.timbertrack.sales.fr35_customers.repository.CustomerRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CustomerDocumentService {

    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024; // 10 MB
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf",
            "image/png",
            "image/jpeg",
            "image/jpg"
    );

    private final CustomerRepository customerRepository;
    private final CustomerDocumentRepository documentRepository;
    private final JdbcTemplate jdbcTemplate;

    public CustomerDocumentService(
            CustomerRepository customerRepository,
            CustomerDocumentRepository documentRepository,
            JdbcTemplate jdbcTemplate) {
        this.customerRepository = customerRepository;
        this.documentRepository = documentRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public List<CustomerDocumentResponse> listDocuments(Long customerId) {
        ensureCustomerExists(customerId);
        return documentRepository.findByCustomerIdOrderByCreatedAtDesc(customerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CustomerDocumentResponse uploadDocument(Long customerId, MultipartFile file, String uploadedBy) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ApiException(PlatformErrorCode.NOT_FOUND, "Customer not found"));

        if (file == null || file.isEmpty()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Please select a non-empty file");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "File size must not exceed 10 MB");
        }

        String contentType = file.getContentType() != null
                ? file.getContentType().toLowerCase()
                : "application/octet-stream";
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new ApiException(
                    PlatformErrorCode.VALIDATION_FAILED,
                    "Only PDF, PNG, and JPG files are allowed");
        }

        String originalName = file.getOriginalFilename() != null && !file.getOriginalFilename().isBlank()
                ? file.getOriginalFilename().trim()
                : "document";

        try {
            CustomerDocument doc = new CustomerDocument();
            doc.setCustomer(customer);
            doc.setFileName(originalName);
            doc.setContentType(contentType);
            doc.setFileSize(file.getSize());
            doc.setFileData(file.getBytes());
            doc.setUploadedBy(uploadedBy != null && !uploadedBy.isBlank() ? uploadedBy : "Staff");

            CustomerDocument saved = documentRepository.save(doc);
            return toResponse(saved);
        } catch (IOException ex) {
            throw new ApiException(PlatformErrorCode.INTERNAL_ERROR, "Failed to read uploaded file");
        }
    }

    @Transactional(readOnly = true)
    public CustomerDocument getDocumentEntity(Long customerId, Long documentId) {
        return documentRepository.findByIdAndCustomerId(documentId, customerId)
                .orElseThrow(() -> new ApiException(PlatformErrorCode.NOT_FOUND, "Document not found"));
    }

    @Transactional
    public void deleteDocument(Long customerId, Long documentId) {
        int rows = jdbcTemplate.update(
                "DELETE FROM sales.customer_documents WHERE id = ? AND customer_id = ?",
                documentId,
                customerId
        );
        if (rows == 0) {
            throw new ApiException(PlatformErrorCode.NOT_FOUND, "Document not found");
        }
    }

    private void ensureCustomerExists(Long customerId) {
        if (!customerRepository.existsById(customerId)) {
            throw new ApiException(PlatformErrorCode.NOT_FOUND, "Customer not found");
        }
    }

    private CustomerDocumentResponse toResponse(CustomerDocument d) {
        return new CustomerDocumentResponse(
                d.getId(),
                d.getCustomer().getId(),
                d.getFileName(),
                d.getContentType(),
                d.getFileSize(),
                d.getUploadedBy(),
                d.getCreatedAt()
        );
    }
}
