package lk.timbertrack.useraccess.fr02_user_management.service;

import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.useraccess.fr01_authentication.domain.Role;
import lk.timbertrack.useraccess.fr01_authentication.domain.RolePermission;
import lk.timbertrack.useraccess.fr01_authentication.repository.RolePermissionRepository;
import lk.timbertrack.useraccess.fr01_authentication.repository.RoleRepository;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.RolePermissionRequest;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.RolePermissionResponse;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.RoleRequest;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.RoleResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-02 User management: business logic for auth.roles.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class RoleService extends CrudService<Role, RoleRequest, RoleResponse> {

    private static final Set<String> FILTERS = Set.of("code", "name", "description", "isSystem", "active");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "code", "name", "description", "isSystem", "active");
    private static final Set<String> SEARCH = Set.of("code", "name");

    private final RolePermissionRepository rolePermissionRepository;

    public RoleService(RoleRepository repository, AuditService audit, RolePermissionRepository rolePermissionRepository) {
        super(repository, audit);
        this.rolePermissionRepository = rolePermissionRepository;
    }

    @Override
    protected String auditName() {
        return "auth.roles";
    }

    @Override
    protected Role newEntity() {
        return new Role();
    }

    @Override
    protected void apply(RoleRequest request, Role entity) {
        RoleMapper.apply(request, entity);
    }

    @Override
    protected RoleResponse toResponse(Role entity) {
        return RoleMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(RoleRequest request) {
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
    protected void beforeCreate(Role e, RoleRequest r) {
        // TODO(FR-02): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(Role e, RoleRequest r) {
        // TODO(FR-02): block changes that the current status does not allow (for example after approval).
    }


    /** auth.role_permissions rows under one roles row. */
    @Transactional(readOnly = true)
    public List<RolePermissionResponse> listPermissions(Long id) {
        load(id);
        return rolePermissionRepository.findByRoleIdOrderByIdAsc(id).stream().map(RolePermissionMapper::toResponse).toList();
    }

    /** Adds one auth.role_permissions row under a roles row. */
    @Transactional
    public RolePermissionResponse addRolePermission(Long id, RolePermissionRequest request) {
        load(id);
        // TODO(FR-02): check the parent's status allows new permissions and apply any business rule.
        RolePermission child = new RolePermission();
        RolePermissionMapper.apply(request, child);
        child.setRoleId(id);
        child = rolePermissionRepository.saveAndFlush(child);
        RolePermissionResponse out = RolePermissionMapper.toResponse(child);
        audit.record("CREATE", "auth.role_permissions", child.getId(), null, out);
        return out;
    }
}
