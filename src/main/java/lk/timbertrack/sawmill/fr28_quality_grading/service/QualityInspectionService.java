package lk.timbertrack.sawmill.fr28_quality_grading.service;

import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.sawmill.fr28_quality_grading.api.dto.InspectionEvidenceRequest;
import lk.timbertrack.sawmill.fr28_quality_grading.api.dto.InspectionEvidenceResponse;
import lk.timbertrack.sawmill.fr28_quality_grading.api.dto.QualityInspectionRequest;
import lk.timbertrack.sawmill.fr28_quality_grading.api.dto.QualityInspectionResponse;
import lk.timbertrack.sawmill.fr28_quality_grading.domain.InspectionEvidence;
import lk.timbertrack.sawmill.fr28_quality_grading.domain.QualityInspection;
import lk.timbertrack.sawmill.fr28_quality_grading.repository.InspectionEvidenceRepository;
import lk.timbertrack.sawmill.fr28_quality_grading.repository.QualityInspectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-28 Quality grading: business logic for sawmill.quality_inspections.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class QualityInspectionService extends CrudService<QualityInspection, QualityInspectionRequest, QualityInspectionResponse> {

    private static final Set<String> FILTERS = Set.of("inspectionNo", "outputId", "inspectorId", "result", "gradeAssigned");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "inspectionNo", "outputId", "inspectedAt", "inspectorId", "result", "moisturePct", "gradeAssigned");
    private static final Set<String> SEARCH = Set.of("inspectionNo", "gradeAssigned");

    private final ReferenceGenerator references;
    private final InspectionEvidenceRepository inspectionEvidenceRepository;

    public QualityInspectionService(QualityInspectionRepository repository, AuditService audit, ReferenceGenerator references, InspectionEvidenceRepository inspectionEvidenceRepository) {
        super(repository, audit);
        this.references = references;
        this.inspectionEvidenceRepository = inspectionEvidenceRepository;
    }

    @Override
    protected String auditName() {
        return "sawmill.quality_inspections";
    }

    @Override
    protected QualityInspection newEntity() {
        return new QualityInspection();
    }

    @Override
    protected void apply(QualityInspectionRequest request, QualityInspection entity) {
        QualityInspectionMapper.apply(request, entity);
    }

    @Override
    protected QualityInspectionResponse toResponse(QualityInspection entity) {
        return QualityInspectionMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(QualityInspectionRequest request) {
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
    protected void beforeCreate(QualityInspection e, QualityInspectionRequest r) {
        // TODO(FR-28): add business checks for a new row here (see README.md in this folder).
        if (e.getInspectionNo() == null) {
            e.setInspectionNo(references.next("QI"));
        }
    }

    @Override
    protected void beforeUpdate(QualityInspection e, QualityInspectionRequest r) {
        // TODO(FR-28): block changes that the current status does not allow (for example after approval).
    }


    /** sawmill.inspection_evidence rows under one quality_inspections row. */
    @Transactional(readOnly = true)
    public List<InspectionEvidenceResponse> listEvidence(Long id) {
        load(id);
        return inspectionEvidenceRepository.findByInspectionIdOrderByIdAsc(id).stream().map(InspectionEvidenceMapper::toResponse).toList();
    }

    /** Adds one sawmill.inspection_evidence row under a quality_inspections row. */
    @Transactional
    public InspectionEvidenceResponse addInspectionEvidence(Long id, InspectionEvidenceRequest request) {
        load(id);
        // TODO(FR-28): check the parent's status allows new evidence and apply any business rule.
        InspectionEvidence child = new InspectionEvidence();
        InspectionEvidenceMapper.apply(request, child);
        child.setInspectionId(id);
        child = inspectionEvidenceRepository.saveAndFlush(child);
        InspectionEvidenceResponse out = InspectionEvidenceMapper.toResponse(child);
        audit.record("CREATE", "sawmill.inspection_evidence", child.getId(), null, out);
        return out;
    }
}
