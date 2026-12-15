package lk.timbertrack.useraccess.fr02_user_management.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.useraccess.fr01_authentication.domain.Role;
import lk.timbertrack.useraccess.fr01_authentication.domain.RolePermission;
import lk.timbertrack.useraccess.fr01_authentication.repository.RolePermissionRepository;
import lk.timbertrack.useraccess.fr01_authentication.repository.RoleRepository;
import lk.timbertrack.useraccess.fr01_authentication.service.AuthErrorCode;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.RolePermissionRequest;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.RolePermissionResponse;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.RoleRequest;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.RoleResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-01.14 / FR-01.25 roles and permissions: business logic for auth.roles and auth.role_permissions.
 * Rules: codes are upper-case and unique (ROLE_EXISTS), built-in roles keep their code and stay active,
 * the Administrator role always keeps full access, a new role can copy another role's permissions,
 * and every permission change is audited (FR-01.15). Changes apply at the user's next sign-in.
 */
@Service
public class RoleService extends CrudService<Role, RoleRequest, RoleResponse> {

    private static final Set<String> FILTERS = Set.of("code", "name", "description", "isSystem", "active", "mfaRequired", "external");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "code", "name", "description", "isSystem", "active");
    private static final Set<String> SEARCH = Set.of("code", "name");
    private static final String CODE_PATTERN = "[A-Z][A-Z0-9_]{1,63}";
    private static final String ADMIN = "ADMIN";

    private final RoleRepository roles;
    private final RolePermissionRepository rolePermissionRepository;
    private final JdbcTemplate jdbc;

    public RoleService(RoleRepository repository, AuditService audit, RolePermissionRepository rolePermissionRepository, JdbcTemplate jdbc) {
        super(repository, audit);
        this.roles = repository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.jdbc = jdbc;
    }

    @Override
    protected String auditName() {
        return "auth.roles";
    }

    @Override
    protected Role newEntity() {
        return new Role();
    }

    /** The code is set here (create only) and checked before the entity changes, so a duplicate answers ROLE_EXISTS. */
    @Override
    protected void apply(RoleRequest request, Role entity) {
        if (entity.getId() == null) {
            String code = codeFor(request);
            if (roles.existsByCodeAndIdNot(code, -1L)) {
                throw new ApiException(AuthErrorCode.ROLE_EXISTS, "A role with the code " + code + " already exists");
            }
            entity.setCode(code);
            entity.setIsSystem(Boolean.FALSE);
        } else if (request.code() != null && !request.code().trim().toUpperCase(Locale.ROOT).equals(entity.getCode())) {
            if (Boolean.TRUE.equals(entity.getIsSystem())) {
                throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Built-in roles keep their code");
            }
            String code = checkedCode(request.code());
            if (roles.existsByCodeAndIdNot(code, entity.getId())) {
                throw new ApiException(AuthErrorCode.ROLE_EXISTS, "A role with the code " + code + " already exists");
            }
            entity.setCode(code);
        }
        RoleMapper.apply(request, entity);
    }

    @Override
    protected RoleResponse toResponse(Role entity) {
        Long count = jdbc.queryForObject("""
                SELECT count(*) FROM auth.user_roles ur JOIN auth.users u ON u.id = ur.user_id
                 WHERE ur.role_id = ? AND u.status <> 'DEACTIVATED'
                """, Long.class, entity.getId());
        return RoleMapper.toResponse(entity, count == null ? 0 : count);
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
        if (e.getName() == null || e.getName().isBlank()) {
            e.setName(e.getCode());
        }
        if (r.copyFrom() != null && !r.copyFrom().isBlank() && roles.findByCode(r.copyFrom().trim().toUpperCase(Locale.ROOT)).isEmpty()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "copyFrom: no role with the code " + r.copyFrom());
        }
    }

    /** FR-01.25: copies the permissions of the copyFrom role. */
    @Override
    protected void afterCreate(Role e, RoleRequest r) {
        if (r.copyFrom() == null || r.copyFrom().isBlank()) {
            return;
        }
        Role source = roles.findByCode(r.copyFrom().trim().toUpperCase(Locale.ROOT)).orElseThrow();
        for (RolePermission from : rolePermissionRepository.findByRoleIdOrderByIdAsc(source.getId())) {
            RolePermission copy = new RolePermission();
            copy.setRoleId(e.getId());
            copy.setArea(from.getArea());
            copy.setCanCreate(from.getCanCreate());
            copy.setCanRead(from.getCanRead());
            copy.setCanUpdate(from.getCanUpdate());
            copy.setCanApprove(from.getCanApprove());
            rolePermissionRepository.save(copy);
        }
        rolePermissionRepository.flush();
        audit.record("COPY_PERMISSIONS", "auth.roles", e.getId(), null, source.getCode());
    }

    @Override
    protected void beforeUpdate(Role e, RoleRequest r) {
        if (Boolean.FALSE.equals(e.getActive()) && Boolean.TRUE.equals(e.getIsSystem())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Built-in roles cannot be deactivated");
        }
    }

    /** auth.role_permissions rows under one roles row. */
    @Transactional(readOnly = true)
    public List<RolePermissionResponse> listPermissions(Long id) {
        load(id);
        return rolePermissionRepository.findByRoleIdOrderByIdAsc(id).stream().map(RolePermissionMapper::toResponse).toList();
    }

    /** Adds one auth.role_permissions row under a roles row (one row per area). */
    @Transactional
    public RolePermissionResponse addRolePermission(Long id, RolePermissionRequest request) {
        Role role = requireEditable(id);
        String area = checkedArea(request.area());
        if (rolePermissionRepository.findByRoleIdAndArea(id, area).isPresent()) {
            throw new ApiException(PlatformErrorCode.DATA_CONFLICT,
                    "This role already has permissions for " + area + ": change them with PUT /roles/" + id + "/permissions");
        }
        RolePermission child = new RolePermission();
        RolePermissionMapper.apply(request, child);
        child.setArea(area);
        child.setRoleId(role.getId());
        child = rolePermissionRepository.saveAndFlush(child);
        RolePermissionResponse out = RolePermissionMapper.toResponse(child);
        audit.record("CREATE", "auth.role_permissions", child.getId(), null, out);
        return out;
    }

    /**
     * FR-01.14 edit permissions: sets the given areas (missing flags = false). Areas not in the list keep their
     * current rights. Returns the whole matrix of the role.
     */
    @Transactional
    public List<RolePermissionResponse> setPermissions(Long id, List<RolePermissionRequest> requests) {
        Role role = requireEditable(id);
        Set<String> seen = new HashSet<>();
        List<RolePermissionResponse> before = listPermissions(id);
        for (RolePermissionRequest request : requests == null ? List.<RolePermissionRequest>of() : requests) {
            String area = checkedArea(request.area());
            if (!seen.add(area)) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Area " + area + " is listed twice");
            }
            RolePermission row = rolePermissionRepository.findByRoleIdAndArea(id, area).orElseGet(() -> {
                RolePermission created = new RolePermission();
                created.setRoleId(role.getId());
                created.setArea(area);
                return created;
            });
            row.setCanCreate(Boolean.TRUE.equals(request.canCreate()));
            row.setCanRead(Boolean.TRUE.equals(request.canRead()));
            row.setCanUpdate(Boolean.TRUE.equals(request.canUpdate()));
            row.setCanApprove(Boolean.TRUE.equals(request.canApprove()));
            rolePermissionRepository.save(row);
        }
        rolePermissionRepository.flush();
        List<RolePermissionResponse> after = listPermissions(id);
        audit.record("SET_PERMISSIONS", "auth.roles", id, before, after);
        return after;
    }

    /** The role must be active, and the Administrator role always keeps full access. */
    private Role requireEditable(Long id) {
        Role role = load(id);
        if (ADMIN.equals(role.getCode())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "The Administrator role always has full access");
        }
        if (!Boolean.TRUE.equals(role.getActive())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Reactivate the role before changing its permissions");
        }
        return role;
    }

    private static String checkedArea(String raw) {
        String area = raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        boolean known = Arrays.stream(Area.values()).anyMatch(a -> a.name().equals(area));
        if (!known) {
            List<String> names = new ArrayList<>();
            Arrays.stream(Area.values()).forEach(a -> names.add(a.name()));
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "area must be one of " + String.join(", ", names));
        }
        return area;
    }

    /** The code from the request, or one made from the name ("Field supervisor" becomes FIELD_SUPERVISOR). */
    private static String codeFor(RoleRequest request) {
        if (request.code() != null && !request.code().isBlank()) {
            return checkedCode(request.code());
        }
        if (request.name() == null || request.name().isBlank()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Send a code or a name for the new role");
        }
        String made = request.name().trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_").replaceAll("^_+|_+$", "");
        return checkedCode(made);
    }

    private static String checkedCode(String raw) {
        String code = raw.trim().toUpperCase(Locale.ROOT);
        if (!code.matches(CODE_PATTERN)) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                    "A role code has 2 to 64 capital letters, numbers or _ and starts with a letter");
        }
        return code;
    }
}
