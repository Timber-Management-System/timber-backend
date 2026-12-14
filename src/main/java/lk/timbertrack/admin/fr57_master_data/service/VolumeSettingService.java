package lk.timbertrack.admin.fr57_master_data.service;

import java.util.Set;
import lk.timbertrack.admin.fr57_master_data.api.dto.VolumeSettingRequest;
import lk.timbertrack.admin.fr57_master_data.api.dto.VolumeSettingResponse;
import lk.timbertrack.admin.fr57_master_data.domain.VolumeSetting;
import lk.timbertrack.admin.fr57_master_data.repository.VolumeSettingRepository;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.web.ActionRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-57 Master data: business logic for admin.volume_settings.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class VolumeSettingService extends CrudService<VolumeSetting, VolumeSettingRequest, VolumeSettingResponse> {

    private static final Set<String> FILTERS = Set.of("formula", "roundingScale", "effectiveFrom", "status", "approvedBy");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "formula", "barkAllowancePct", "roundingScale", "effectiveFrom", "status", "approvedBy");
    private static final Set<String> SEARCH = Set.of();

    public VolumeSettingService(VolumeSettingRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "admin.volume_settings";
    }

    @Override
    protected VolumeSetting newEntity() {
        return new VolumeSetting();
    }

    @Override
    protected void apply(VolumeSettingRequest request, VolumeSetting entity) {
        VolumeSettingMapper.apply(request, entity);
    }

    @Override
    protected VolumeSettingResponse toResponse(VolumeSetting entity) {
        return VolumeSettingMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(VolumeSettingRequest request) {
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
    protected void beforeCreate(VolumeSetting e, VolumeSettingRequest r) {
        // TODO(FR-57): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(VolumeSetting e, VolumeSettingRequest r) {
        // TODO(FR-57): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Send the settings for approval.
     * Status: DRAFT -> PENDING.
     */
    @Transactional
    public VolumeSettingResponse submit(Long id, ActionRequest body) {
        // TODO(FR-57): add any extra checks this step needs.
        return transition(id, body, "submit", Set.of("DRAFT"), "PENDING", false, e -> { });
    }

    /**
     * Approve new volume settings. BR-07: approver must not be the maker. BR-13: retire the previous APPROVED row in the same transaction.
     * Status: PENDING -> APPROVED. Records approved_by / approved_at and checks BR-07 (maker cannot approve).
     */
    @Transactional
    public VolumeSettingResponse approve(Long id, ActionRequest body) {
        // TODO(FR-57): call BR-07, BR-13 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "approve", Set.of("PENDING"), "APPROVED", true, e -> { });
    }

}
