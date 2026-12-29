package lk.timbertrack.felling.fr19_offline_capture.service;

import java.time.Instant;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.felling.fr19_offline_capture.api.dto.FieldSyncEntryRequest;
import lk.timbertrack.felling.fr19_offline_capture.api.dto.FieldSyncEntryResponse;
import lk.timbertrack.felling.fr19_offline_capture.domain.FieldSyncEntry;
import lk.timbertrack.felling.fr19_offline_capture.repository.FieldSyncEntryRepository;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

/**
 * FR-19 Offline field capture (WR-05): business logic for felling.field_sync_entries.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class FieldSyncEntryService extends CrudService<FieldSyncEntry, FieldSyncEntryRequest, FieldSyncEntryResponse> {

    private static final Set<String> FILTERS = Set.of("clientUuid", "deviceId", "userId", "entityType", "status", "error", "resultId");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "clientUuid", "deviceId", "userId", "entityType", "status", "error", "resultId", "receivedAt");
    private static final Set<String> SEARCH = Set.of("entityType", "deviceId");

    public FieldSyncEntryService(FieldSyncEntryRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "felling.field_sync_entries";
    }

    @Override
    protected FieldSyncEntry newEntity() {
        return new FieldSyncEntry();
    }

    @Override
    protected void apply(FieldSyncEntryRequest request, FieldSyncEntry entity) {
        FieldSyncEntryMapper.apply(request, entity);
    }

    @Override
    protected FieldSyncEntryResponse toResponse(FieldSyncEntry entity) {
        return FieldSyncEntryMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(FieldSyncEntryRequest request) {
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
    protected void beforeCreate(FieldSyncEntry e, FieldSyncEntryRequest r) {
        // Rows are normally written by POST /field-capture/sync (OfflineSyncService), which applies the entry.
        e.setUserId(CurrentUser.requireId());
        if (e.getReceivedAt() == null) {
            e.setReceivedAt(Instant.now());
        }
    }

    /** A sync entry is a receipt of what the phone sent: it is never edited, only sent again with the same clientUuid. */
    @Override
    protected void beforeUpdate(FieldSyncEntry e, FieldSyncEntryRequest r) {
        throw new ApiException(PlatformErrorCode.INVALID_STATUS,
                "A sync entry can't be changed: send it again to POST /field-capture/sync with the same clientUuid");
    }

    /** Users only ever see their own rows. */
    @Override
    protected Specification<FieldSyncEntry> scope() {
        Long me = CurrentUser.requireId();
        return (root, query, cb) -> cb.equal(root.get("userId"), me);
    }


}
