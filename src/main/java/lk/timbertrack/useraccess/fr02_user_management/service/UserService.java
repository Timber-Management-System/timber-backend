package lk.timbertrack.useraccess.fr02_user_management.service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.useraccess.fr01_authentication.domain.UserAccount;
import lk.timbertrack.useraccess.fr01_authentication.repository.UserAccountRepository;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.UserRequest;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.UserResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-02 User management: business logic for auth.users.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class UserService extends CrudService<UserAccount, UserRequest, UserResponse> {

    private static final Set<String> FILTERS = Set.of("email", "fullName", "phone", "status", "customerId", "mfaRequired", "failedCount");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "email", "fullName", "phone", "status", "customerId", "mfaRequired", "failedCount", "lockedUntil", "lastLoginAt", "passwordChanged");
    private static final Set<String> SEARCH = Set.of("email", "fullName");

    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;

    public UserService(UserAccountRepository repository, AuditService audit, PasswordEncoder passwordEncoder, JdbcTemplate jdbc) {
        super(repository, audit);
        this.passwordEncoder = passwordEncoder;
        this.jdbc = jdbc;
    }

    @Override
    protected String auditName() {
        return "auth.users";
    }

    @Override
    protected UserAccount newEntity() {
        return new UserAccount();
    }

    @Override
    protected void apply(UserRequest request, UserAccount entity) {
        UserMapper.apply(request, entity);
    }

    @Override
    protected UserResponse toResponse(UserAccount entity) {
        return UserMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(UserRequest request) {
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
    protected void beforeCreate(UserAccount e, UserRequest r) {
        // TODO(FR-02): add business checks for a new row here (see README.md in this folder).
        if (r.password() == null || r.password().isBlank()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "password is required for a new user");
        }
        e.setPasswordHash(passwordEncoder.encode(r.password()));
        e.setPasswordChanged(Instant.now());
    }

    @Override
    protected void beforeUpdate(UserAccount e, UserRequest r) {
        // TODO(FR-02): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Lock a user account.
     * Status: ACTIVE -> LOCKED.
     */
    @Transactional
    public UserResponse lock(Long id, ActionRequest body) {
        // TODO(FR-02): add any extra checks this step needs.
        return transition(id, body, "lock", Set.of("ACTIVE"), "LOCKED", false, e -> { });
    }

    /**
     * Unlock a user account.
     * Status: LOCKED -> ACTIVE.
     */
    @Transactional
    public UserResponse unlock(Long id, ActionRequest body) {
        // TODO(FR-02): add any extra checks this step needs.
        return transition(id, body, "unlock", Set.of("LOCKED"), "ACTIVE", false, e -> { });
    }

    /**
     * Deactivate a user (BR-09: users are never deleted).
     * Status: ACTIVE / LOCKED -> DEACTIVATED.
     */
    @Transactional
    public UserResponse deactivate(Long id, ActionRequest body) {
        // TODO(FR-02): add any extra checks this step needs.
        return transition(id, body, "deactivate", Set.of("ACTIVE", "LOCKED"), "DEACTIVATED", false, e -> { });
    }


    /** Role ids given to one user. */
    @Transactional(readOnly = true)
    public List<Long> roleIds(Long id) {
        load(id);
        return jdbc.queryForList("SELECT role_id FROM auth.user_roles WHERE user_id = ? ORDER BY role_id", Long.class, id);
    }

    /**
     * Replaces the roles of a user. auth.user_roles is a link table: removing a role is the one place where
     * rows are deleted, so it is done with an UPDATE-free "insert missing / delete removed" pair in SQL.
     * The app database user needs DELETE on auth.user_roles only (granted in the grants migration).
     */
    @Transactional
    public List<Long> setRoles(Long id, List<Long> roleIds) {
        load(id);
        List<Long> wanted = roleIds == null ? List.of() : roleIds;
        Long by = CurrentUser.idOrNull();
        jdbc.update("DELETE FROM auth.user_roles WHERE user_id = ? AND NOT (role_id = ANY (?))", id, wanted.toArray(new Long[0]));
        for (Long roleId : wanted) {
            jdbc.update("INSERT INTO auth.user_roles (user_id, role_id, assigned_at, assigned_by) VALUES (?, ?, now(), ?) ON CONFLICT DO NOTHING",
                    id, roleId, by);
        }
        audit.record("SET_ROLES", "auth.users", id, null, wanted);
        return roleIds(id);
    }

    @Override
    protected void afterCreate(UserAccount e, UserRequest r) {
        if (r.roleIds() != null) {
            setRoles(e.getId(), r.roleIds());
        }
    }
}
