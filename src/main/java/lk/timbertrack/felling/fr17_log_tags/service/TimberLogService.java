package lk.timbertrack.felling.fr17_log_tags.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.felling.fr17_log_tags.api.dto.TimberLogRequest;
import lk.timbertrack.felling.fr17_log_tags.api.dto.TimberLogResponse;
import lk.timbertrack.felling.fr17_log_tags.domain.TimberLog;
import lk.timbertrack.felling.fr17_log_tags.repository.TimberLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-17 Log tags: business logic for felling.logs.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class TimberLogService extends CrudService<TimberLog, TimberLogRequest, TimberLogResponse> {

    private static final Set<String> FILTERS = Set.of("logNo", "felledTreeId", "speciesId", "grade", "qrCode", "status");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "logNo", "felledTreeId", "speciesId", "lengthM", "smallEndCm", "largeEndCm", "midGirthCm", "volumeM3", "grade", "qrCode", "status");
    private static final Set<String> SEARCH = Set.of("logNo", "qrCode");

    private final ReferenceGenerator references;

    public TimberLogService(TimberLogRepository repository, AuditService audit, ReferenceGenerator references) {
        super(repository, audit);
        this.references = references;
    }

    @Override
    protected String auditName() {
        return "felling.logs";
    }

    @Override
    protected TimberLog newEntity() {
        return new TimberLog();
    }

    @Override
    protected void apply(TimberLogRequest request, TimberLog entity) {
        TimberLogMapper.apply(request, entity);
    }

    @Override
    protected TimberLogResponse toResponse(TimberLog entity) {
        return TimberLogMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(TimberLogRequest request) {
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
    protected void beforeCreate(TimberLog e, TimberLogRequest r) {
        // TODO(FR-17): On create: BR-03 felled_tree_id is required (LogTraceabilityRule); BR-13 compute volume_m3 with VolumeCalculator using the APPROVED volume settings; BR-15 check the bark basis.
        if (e.getLogNo() == null) {
            e.setLogNo(references.next("LOG"));
        }
    }

    @Override
    protected void beforeUpdate(TimberLog e, TimberLogRequest r) {
        // TODO(FR-17): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Void a wrongly tagged log (BR-09: never delete).
     * Status: ACTIVE -> VOIDED.
     */
    @Transactional
    public TimberLogResponse voidRecord(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-17): add any extra checks this step needs.
        return transition(id, body, "void", Set.of("ACTIVE"), "VOIDED", false, e -> { });
    }

}
