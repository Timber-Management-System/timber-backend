package lk.timbertrack.licence.fr09_permit_documents.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.licence.fr09_permit_documents.api.dto.PermitDocumentRequest;
import lk.timbertrack.licence.fr09_permit_documents.api.dto.PermitDocumentResponse;
import lk.timbertrack.licence.fr09_permit_documents.domain.PermitDocument;
import lk.timbertrack.licence.fr09_permit_documents.repository.PermitDocumentRepository;
import org.springframework.stereotype.Service;

/**
 * FR-09 Permit documents: business logic for licence.permit_documents.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class PermitDocumentService extends CrudService<PermitDocument, PermitDocumentRequest, PermitDocumentResponse> {

    private static final Set<String> FILTERS = Set.of("permitKind", "permitId", "fileId", "docType", "docNo", "expiresOn");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "permitKind", "permitId", "fileId", "docType", "docNo", "expiresOn");
    private static final Set<String> SEARCH = Set.of("docNo", "docType");

    public PermitDocumentService(PermitDocumentRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "licence.permit_documents";
    }

    @Override
    protected PermitDocument newEntity() {
        return new PermitDocument();
    }

    @Override
    protected void apply(PermitDocumentRequest request, PermitDocument entity) {
        PermitDocumentMapper.apply(request, entity);
    }

    @Override
    protected PermitDocumentResponse toResponse(PermitDocument entity) {
        return PermitDocumentMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(PermitDocumentRequest request) {
        return request.version();
    }

    @Override
    protected Set<String> filterFields() {
        return FILTERS;
    }

    @Override
    protected Set<String> sortFields() {
        return SORTS;
    }

    @Override
    protected Set<String> searchFields() {
        return SEARCH;
    }

    @Override
    protected void beforeCreate(PermitDocument e, PermitDocumentRequest r) {
        // TODO(FR-09): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(PermitDocument e, PermitDocumentRequest r) {
        // TODO(FR-09): block changes that the current status does not allow (for example after approval).
    }


}
