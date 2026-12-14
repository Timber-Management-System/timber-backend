package lk.timbertrack.licence.fr09_permit_documents.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of licence.permit_documents.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record PermitDocumentRequest(
        @Size(max = 64) String permitKind,
        Long permitId,
        Long fileId,
        @Size(max = 64) String docType,
        @Size(max = 64) String docNo,
        LocalDate expiresOn,
        @NotNull(groups = OnUpdate.class) Long version) {
}
