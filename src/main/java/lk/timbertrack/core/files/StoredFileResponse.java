package lk.timbertrack.core.files;

import java.time.Instant;

/** Metadata of an uploaded file (admin.files). Other tables point to it with a file_id column. */
public record StoredFileResponse(Long id, String sha256, String originalName, String contentType, long sizeBytes, Instant uploadedAt) {
}
