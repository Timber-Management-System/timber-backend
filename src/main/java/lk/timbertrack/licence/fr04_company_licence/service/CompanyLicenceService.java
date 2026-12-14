package lk.timbertrack.licence.fr04_company_licence.service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.licence.fr04_company_licence.api.dto.CompanyLicenceRequest;
import lk.timbertrack.licence.fr04_company_licence.api.dto.CompanyLicenceResponse;
import lk.timbertrack.licence.fr04_company_licence.api.dto.LicenceDocumentRequest;
import lk.timbertrack.licence.fr04_company_licence.api.dto.LicenceDocumentResponse;
import lk.timbertrack.licence.fr04_company_licence.domain.CompanyLicence;
import lk.timbertrack.licence.fr04_company_licence.domain.LicenceDocument;
import lk.timbertrack.licence.fr04_company_licence.repository.CompanyLicenceRepository;
import lk.timbertrack.licence.fr04_company_licence.repository.LicenceDocumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-04 Company licence: business logic for licence.company_licences.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class CompanyLicenceService extends CrudService<CompanyLicence, CompanyLicenceRequest, CompanyLicenceResponse> {

    private static final Set<String> FILTERS = Set.of("licenceNo", "licenceType", "issuingAuthority", "holderName", "issuedOn", "expiresOn", "status", "notes");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "licenceNo", "licenceType", "issuingAuthority", "holderName", "issuedOn", "expiresOn", "status", "notes");
    private static final Set<String> SEARCH = Set.of("licenceNo", "holderName");

    private final LicenceDocumentRepository licenceDocumentRepository;

    public CompanyLicenceService(CompanyLicenceRepository repository, AuditService audit, LicenceDocumentRepository licenceDocumentRepository) {
        super(repository, audit);
        this.licenceDocumentRepository = licenceDocumentRepository;
    }

    @Override
    protected String auditName() {
        return "licence.company_licences";
    }

    @Override
    protected CompanyLicence newEntity() {
        return new CompanyLicence();
    }

    @Override
    protected void apply(CompanyLicenceRequest request, CompanyLicence entity) {
        CompanyLicenceMapper.apply(request, entity);
    }

    @Override
    protected CompanyLicenceResponse toResponse(CompanyLicence entity) {
        return CompanyLicenceMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(CompanyLicenceRequest request) {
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
    protected void beforeCreate(CompanyLicence e, CompanyLicenceRequest r) {
        // TODO(FR-04): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(CompanyLicence e, CompanyLicenceRequest r) {
        // TODO(FR-04): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Suspend a licence. BR-06 then blocks new permits and felling under it.
     * Status: ACTIVE -> SUSPENDED.
     */
    @Transactional
    public CompanyLicenceResponse suspend(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-04): call BR-06 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "suspend", Set.of("ACTIVE"), "SUSPENDED", false, e -> { });
    }

    /**
     * Reinstate a suspended licence.
     * Status: SUSPENDED -> ACTIVE.
     */
    @Transactional
    public CompanyLicenceResponse reinstate(Long id, ActionRequest body) {
        // TODO(FR-04): add any extra checks this step needs.
        return transition(id, body, "reinstate", Set.of("SUSPENDED"), "ACTIVE", false, e -> { });
    }

    /** licence.licence_documents rows under one company_licences row. */
    @Transactional(readOnly = true)
    public List<LicenceDocumentResponse> listDocuments(Long id) {
        load(id);
        return licenceDocumentRepository.findByLicenceIdOrderByIdAsc(id).stream().map(LicenceDocumentMapper::toResponse).toList();
    }

    /** Adds one licence.licence_documents row under a company_licences row. */
    @Transactional
    public LicenceDocumentResponse addLicenceDocument(Long id, LicenceDocumentRequest request) {
        load(id);
        // TODO(FR-04): check the parent's status allows new documents and apply any business rule.
        LicenceDocument child = new LicenceDocument();
        LicenceDocumentMapper.apply(request, child);
        child.setLicenceId(id);
        if (child.getUploadedAt() == null) {
            child.setUploadedAt(Instant.now());
        }
        child = licenceDocumentRepository.saveAndFlush(child);
        LicenceDocumentResponse out = LicenceDocumentMapper.toResponse(child);
        audit.record("CREATE", "licence.licence_documents", child.getId(), null, out);
        return out;
    }
}
