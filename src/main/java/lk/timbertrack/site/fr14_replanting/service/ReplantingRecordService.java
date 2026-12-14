package lk.timbertrack.site.fr14_replanting.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.site.fr14_replanting.api.dto.ReplantingRecordRequest;
import lk.timbertrack.site.fr14_replanting.api.dto.ReplantingRecordResponse;
import lk.timbertrack.site.fr14_replanting.domain.ReplantingRecord;
import lk.timbertrack.site.fr14_replanting.repository.ReplantingRecordRepository;
import org.springframework.stereotype.Service;

/**
 * FR-14 Replanting: business logic for site.replanting_records.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class ReplantingRecordService extends CrudService<ReplantingRecord, ReplantingRecordRequest, ReplantingRecordResponse> {

    private static final Set<String> FILTERS = Set.of("siteId", "lotId", "speciesId", "seedlings", "plantedOn", "checkedOn", "notes");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "siteId", "lotId", "speciesId", "seedlings", "plantedOn", "survivalPct", "checkedOn", "notes");
    private static final Set<String> SEARCH = Set.of("notes");

    public ReplantingRecordService(ReplantingRecordRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "site.replanting_records";
    }

    @Override
    protected ReplantingRecord newEntity() {
        return new ReplantingRecord();
    }

    @Override
    protected void apply(ReplantingRecordRequest request, ReplantingRecord entity) {
        ReplantingRecordMapper.apply(request, entity);
    }

    @Override
    protected ReplantingRecordResponse toResponse(ReplantingRecord entity) {
        return ReplantingRecordMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(ReplantingRecordRequest request) {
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
    protected void beforeCreate(ReplantingRecord e, ReplantingRecordRequest r) {
        // TODO(FR-14): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(ReplantingRecord e, ReplantingRecordRequest r) {
        // TODO(FR-14): block changes that the current status does not allow (for example after approval).
    }


}
