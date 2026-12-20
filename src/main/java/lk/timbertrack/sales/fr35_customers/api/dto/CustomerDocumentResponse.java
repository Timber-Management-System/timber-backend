package lk.timbertrack.sales.fr35_customers.api.dto;

import java.time.Instant;

public record CustomerDocumentResponse(
        Long id,
        Long customerId,
        String fileName,
        String contentType,
        Long fileSize,
        String uploadedBy,
        Instant createdAt
) {}
