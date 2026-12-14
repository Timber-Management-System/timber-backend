package lk.timbertrack.licence.fr04_company_licence.api.dto;

import jakarta.validation.constraints.Size;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one licence.licence_documents row under its parent. The parent id comes from the URL.
 */
public record LicenceDocumentRequest(
        Long fileId,
        @Size(max = 64) String docType) {
}
