package lk.timbertrack.useraccess.fr02_user_management.service;

import java.sql.Array;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.crud.GenericSpecs;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.useraccess.fr01_authentication.domain.UserAccount;
import lk.timbertrack.useraccess.fr01_authentication.repository.UserAccountRepository;
import lk.timbertrack.useraccess.fr01_authentication.service.AuthErrorCode;
import lk.timbertrack.useraccess.fr01_authentication.service.PasswordResetService;
import lk.timbertrack.useraccess.fr01_authentication.service.PasswordService;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.AdminResetPasswordRequest;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.OpenItemResponse;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.UserRequest;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.UserResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * FR-02 User management: business logic for auth.users.
 * Get / create / update use {@link CrudService} (version check, audit log); list adds the role and search filters.
 * Rules: unique e-mail (EMAIL_TAKEN) and employee ID (EMPLOYEE_ID_TAKEN), never leave no active Administrator
 * (LAST_ADMIN), an admin cannot lock or deactivate their own account (OWN_ACCOUNT), users are never deleted (BR-09).
 * Locking, deactivating or setting a temporary password ends the user's sessions.
 */
@Service
public class UserService extends CrudService<UserAccount, UserRequest, UserResponse> {

    private static final Set<String> FILTERS = Set.of("email", "fullName", "employeeId", "phone", "siteTeam", "language", "status",
            "customerId", "mfaRequired", "mustChangePassword", "failedCount");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "email", "fullName", "employeeId", "phone",
            "siteTeam", "status", "customerId", "mfaRequired", "failedCount", "lockedUntil", "lastLoginAt", "passwordChanged");
    private static final Set<String> SEARCH = Set.of("email", "fullName", "employeeId", "phone");
    private static final String ADMIN = "ADMIN";

    private final UserAccountRepository users;
    private final PasswordService passwords;
    private final PasswordResetService resets;
    private final FindByIndexNameSessionRepository<? extends Session> sessions;
    private final JdbcTemplate jdbc;

    public UserService(UserAccountRepository repository, AuditService audit, PasswordService passwords, PasswordResetService resets,
            FindByIndexNameSessionRepository<? extends Session> sessions, JdbcTemplate jdbc) {
        super(repository, audit);
        this.users = repository;
        this.passwords = passwords;
        this.resets = resets;
        this.sessions = sessions;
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

    /** Uniqueness is checked before the entity changes, so the answer is EMAIL_TAKEN and not a database error. */
    @Override
    protected void apply(UserRequest request, UserAccount entity) {
        Long id = entity.getId() == null ? -1L : entity.getId();
        if (request.email() != null && users.existsByEmailIgnoreCaseAndIdNot(request.email().trim(), id)) {
            throw new ApiException(AuthErrorCode.EMAIL_TAKEN, "Another user already has this e-mail");
        }
        String employeeId = UserMapper.blankToNull(request.employeeId());
        if (employeeId != null && users.existsByEmployeeIdIgnoreCaseAndIdNot(employeeId, id)) {
            throw new ApiException(AuthErrorCode.EMPLOYEE_ID_TAKEN, "Another user already has this employee ID");
        }
        UserMapper.apply(request, entity);
    }

    @Override
    protected UserResponse toResponse(UserAccount entity) {
        List<String> roles = new ArrayList<>();
        boolean[] mfaEnabled = {false};
        jdbc.query("""
                SELECT coalesce(array_agg(r.code ORDER BY r.code) FILTER (WHERE r.code IS NOT NULL), '{}') AS roles,
                       EXISTS (SELECT 1 FROM auth.user_mfa m WHERE m.user_id = ? AND m.enabled AND m.enrolled_at IS NOT NULL) AS mfa
                  FROM auth.user_roles ur JOIN auth.roles r ON r.id = ur.role_id AND r.active
                 WHERE ur.user_id = ?
                """, rs -> {
                    Array array = rs.getArray("roles");
                    roles.addAll(Arrays.asList((String[]) array.getArray()));
                    mfaEnabled[0] = rs.getBoolean("mfa");
                }, entity.getId(), entity.getId());
        return UserMapper.toResponse(entity, roles, mfaEnabled[0]);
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

    /**
     * FR-02.1 list with paging and filters: any filter field, role (a role code), and search text in q (or search,
     * the frontend's name for it) over name, e-mail, employee ID and mobile.
     */
    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(PageQuery query, Map<String, String> params) {
        PageQuery q = query == null ? PageQuery.defaults() : query;
        Map<String, String> p = params == null ? Map.of() : params;
        String text = q.q() != null && !q.q().isBlank() ? q.q() : p.get("search");
        List<Specification<UserAccount>> parts = new ArrayList<>();
        p.forEach((key, value) -> {
            if (!PageQuery.RESERVED.contains(key) && value != null && !value.isBlank() && FILTERS.contains(key)) {
                parts.add(GenericSpecs.equalTo(key, value));
            }
        });
        if (text != null && !text.isBlank()) {
            parts.add(GenericSpecs.search(SEARCH, text));
        }
        String role = p.get("role");
        if (role != null && !role.isBlank()) {
            List<Long> ids = jdbc.queryForList("""
                    SELECT ur.user_id FROM auth.user_roles ur JOIN auth.roles r ON r.id = ur.role_id WHERE r.code = ?
                    """, Long.class, role.trim().toUpperCase());
            parts.add((root, cq, cb) -> ids.isEmpty() ? cb.disjunction() : root.get("id").in(ids));
        }
        Page<UserAccount> page = repository.findAll(GenericSpecs.all(parts),
                PageRequest.of(q.pageIndex(), q.size(), q.toSort(SORTS)));
        return new PageResponse<>(page.getContent().stream().map(this::toResponse).toList(), q.pageNumber(), q.size(),
                page.getTotalElements());
    }

    /** FR-02.2 / FR-02.3: password or invite, optional forced change, active flag. */
    @Override
    protected void beforeCreate(UserAccount e, UserRequest r) {
        e.setStatus(Boolean.FALSE.equals(r.active()) ? "DEACTIVATED" : "ACTIVE");
        if (e.getLanguage() == null) {
            e.setLanguage("en");
        }
        if (r.password() != null && !r.password().isBlank()) {
            passwords.setPassword(e, r.password(), Boolean.TRUE.equals(r.forcePasswordChange()));
        } else {
            e.setPasswordHash(passwords.unusableHash());
            e.setMustChangePassword(Boolean.TRUE.equals(r.forcePasswordChange()));
        }
    }

    @Override
    protected void afterCreate(UserAccount e, UserRequest r) {
        List<Long> roleIds = requestedRoleIds(r);
        if (roleIds != null) {
            setRoles(e.getId(), roleIds);
        }
        if (Boolean.TRUE.equals(r.sendInvite()) && "ACTIVE".equals(e.getStatus())) {
            resets.issueAndSend(e, true, clientIp());
        }
    }

    /** FR-02.4 edit, including the role and the active flag (deactivate / reactivate). */
    @Override
    protected void beforeUpdate(UserAccount e, UserRequest r) {
        if (r.password() != null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Set a password with POST /users/{id}/reset-password");
        }
        if (Boolean.FALSE.equals(r.active()) && !"DEACTIVATED".equals(e.getStatus())) {
            requireNotSelf(e.getId(), "deactivate");
            requireAnotherAdmin(e.getId());
            e.setStatus("DEACTIVATED");
            endSessions(e.getEmail());
        } else if (Boolean.TRUE.equals(r.active()) && "DEACTIVATED".equals(e.getStatus())) {
            e.setStatus("ACTIVE");
            e.setFailedCount(0);
            e.setLockedUntil(null);
        }
        if (Boolean.TRUE.equals(r.forcePasswordChange())) {
            e.setMustChangePassword(Boolean.TRUE);
        }
        List<Long> roleIds = requestedRoleIds(r);
        if (roleIds != null) {
            setRoles(e.getId(), roleIds);
        }
    }

    /** Lock a user account (ACTIVE -> LOCKED). Ends their sessions. */
    @Transactional
    public UserResponse lock(Long id, ActionRequest body) {
        requireNotSelf(id, "lock");
        requireAnotherAdmin(id);
        UserResponse out = transition(id, body, "lock", Set.of("ACTIVE"), "LOCKED", false, e -> e.setLockedUntil(null));
        endSessions(out.email());
        return out;
    }

    /** Unlock a user account: LOCKED -> ACTIVE, or clear a sign-in lock (5 wrong passwords) on an ACTIVE user. */
    @Transactional
    public UserResponse unlock(Long id, ActionRequest body) {
        UserAccount e = load(id);
        if ("ACTIVE".equals(e.getStatus()) && e.getLockedUntil() != null && e.getLockedUntil().isAfter(Instant.now())) {
            checkVersion(e, body.version());
            e.setLockedUntil(null);
            e.setFailedCount(0);
            UserAccount saved = repository.saveAndFlush(e);
            audit.record("UNLOCK", auditName(), saved.getId(), Map.of("lockedUntil", "set"), Map.of("lockedUntil", "cleared"));
            return toResponse(saved);
        }
        return transition(id, body, "unlock", Set.of("LOCKED"), "ACTIVE", false, x -> {
            x.setFailedCount(0);
            x.setLockedUntil(null);
        });
    }

    /** Deactivate a user (ACTIVE / LOCKED -> DEACTIVATED). A reason is required. BR-09: users are never deleted. */
    @Transactional
    public UserResponse deactivate(Long id, ActionRequest body) {
        requireReason(body);
        requireNotSelf(id, "deactivate");
        requireAnotherAdmin(id);
        UserResponse out = transition(id, body, "deactivate", Set.of("ACTIVE", "LOCKED"), "DEACTIVATED", false, e -> { });
        endSessions(out.email());
        return out;
    }

    /** Reactivate a deactivated user (DEACTIVATED -> ACTIVE), FR-02.4. */
    @Transactional
    public UserResponse reactivate(Long id, ActionRequest body) {
        return transition(id, body, "reactivate", Set.of("DEACTIVATED"), "ACTIVE", false, e -> {
            e.setFailedCount(0);
            e.setLockedUntil(null);
        });
    }

    /** FR-02.5 admin password reset: e-mailed code or temporary password, optional unlock and forced change. */
    @Transactional
    public void resetPassword(Long id, AdminResetPasswordRequest body) {
        UserAccount e = load(id);
        if ("DEACTIVATED".equals(e.getStatus())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Reactivate the user before resetting the password");
        }
        boolean temporary = "temporary".equals(body.method());
        if (temporary) {
            if (body.temporaryPassword() == null || body.temporaryPassword().isBlank()) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "temporaryPassword is required for method temporary");
            }
            passwords.setPassword(e, body.temporaryPassword(), !Boolean.FALSE.equals(body.forceChange()));
        } else if (Boolean.TRUE.equals(body.forceChange())) {
            e.setMustChangePassword(Boolean.TRUE);
        }
        boolean unlocked = false;
        if (Boolean.TRUE.equals(body.unlock())) {
            unlocked = "LOCKED".equals(e.getStatus()) || e.getLockedUntil() != null;
            e.setStatus("ACTIVE");
            e.setFailedCount(0);
            e.setLockedUntil(null);
        }
        UserAccount saved = repository.saveAndFlush(e);
        if (!temporary) {
            resets.issueAndSend(saved, false, clientIp());
        } else {
            endSessions(saved.getEmail());
        }
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("method", body.method());
        details.put("unlocked", unlocked);
        details.put("mustChangePassword", saved.getMustChangePassword());
        audit.record("ADMIN_PASSWORD_RESET", auditName(), saved.getId(), null, details);
    }

    /** FR-02.3 / FR-42: e-mails a new 24-hour invite code to set the password, for an active user (resend invite). */
    @Transactional
    public void resendInvite(Long id) {
        UserAccount e = load(id);
        if (!"ACTIVE".equals(e.getStatus())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Only an active user can be invited");
        }
        resets.issueAndSend(e, true, clientIp());
        audit.record("INVITE_SENT", auditName(), e.getId(), null, null);
    }

    /** FR-02.6: work still assigned to the user (read-only queries on other modules' tables). */
    @Transactional(readOnly = true)
    public List<OpenItemResponse> openItems(Long id) {
        load(id);
        List<OpenItemResponse> out = new ArrayList<>();
        Long cases = jdbc.queryForObject("""
                SELECT count(*) FROM sales.cases WHERE assigned_to = ? AND status NOT IN ('RESOLVED', 'REJECTED', 'CLOSED')
                """, Long.class, id);
        Long orders = jdbc.queryForObject("""
                SELECT count(*) FROM sawmill.processing_orders WHERE supervisor_id = ? AND status NOT IN ('COMPLETED', 'CANCELLED')
                """, Long.class, id);
        if (cases != null && cases > 0) {
            out.add(new OpenItemResponse("Open customer cases", cases));
        }
        if (orders != null && orders > 0) {
            out.add(new OpenItemResponse("Processing orders they supervise", orders));
        }
        return out;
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
     * Every role must exist and be active; taking ADMIN from the last active admin answers LAST_ADMIN.
     */
    @Transactional
    public List<Long> setRoles(Long id, List<Long> roleIds) {
        load(id);
        List<Long> wanted = roleIds == null ? List.of() : roleIds.stream().filter(Objects::nonNull).distinct().toList();
        if (!wanted.isEmpty()) {
            Integer found = jdbc.queryForObject("SELECT count(*) FROM auth.roles WHERE active AND id = ANY (?)", Integer.class,
                    (Object) wanted.toArray(new Long[0]));
            if (found == null || found != wanted.size()) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Every role must exist and be active");
            }
        }
        Long adminRoleId = jdbc.query("SELECT id FROM auth.roles WHERE code = ?", rs -> rs.next() ? rs.getLong(1) : null, ADMIN);
        if (adminRoleId != null && !wanted.contains(adminRoleId)) {
            requireAnotherAdmin(id);
        }
        Long by = CurrentUser.idOrNull();
        jdbc.update("DELETE FROM auth.user_roles WHERE user_id = ? AND NOT (role_id = ANY (?))", id, wanted.toArray(new Long[0]));
        for (Long roleId : wanted) {
            jdbc.update("INSERT INTO auth.user_roles (user_id, role_id, assigned_at, assigned_by) VALUES (?, ?, now(), ?) ON CONFLICT DO NOTHING",
                    id, roleId, by);
        }
        audit.record("SET_ROLES", "auth.users", id, null, wanted);
        return roleIds(id);
    }

    /** role (a code) wins over roleIds; null when the request does not change the roles. */
    private List<Long> requestedRoleIds(UserRequest r) {
        String code = UserMapper.blankToNull(r.role());
        if (code != null) {
            List<Long> ids = jdbc.queryForList("SELECT id FROM auth.roles WHERE code = ? AND active", Long.class, code.toUpperCase());
            if (ids.isEmpty()) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Unknown or inactive role: " + code);
            }
            return ids;
        }
        return r.roleIds();
    }

    private void requireNotSelf(Long id, String verb) {
        if (id.equals(CurrentUser.idOrNull())) {
            throw new ApiException(AuthErrorCode.OWN_ACCOUNT, "You cannot " + verb + " your own account");
        }
    }

    /** FR-01.24 / FR-02.7: refuses a change that would leave no active Administrator. */
    private void requireAnotherAdmin(Long userId) {
        Boolean isAdmin = jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM auth.users u
                                 JOIN auth.user_roles ur ON ur.user_id = u.id
                                 JOIN auth.roles r ON r.id = ur.role_id AND r.active AND r.code = ?
                                WHERE u.id = ? AND u.status = 'ACTIVE')
                """, Boolean.class, ADMIN, userId);
        if (!Boolean.TRUE.equals(isAdmin)) {
            return;
        }
        Integer others = jdbc.queryForObject("""
                SELECT count(DISTINCT u.id) FROM auth.users u
                  JOIN auth.user_roles ur ON ur.user_id = u.id
                  JOIN auth.roles r ON r.id = ur.role_id AND r.active AND r.code = ?
                 WHERE u.status = 'ACTIVE' AND u.id <> ?
                """, Integer.class, ADMIN, userId);
        if (others == null || others == 0) {
            throw new ApiException(AuthErrorCode.LAST_ADMIN, "This is the last active Administrator. Give another user the Administrator role first.");
        }
    }

    private void endSessions(String email) {
        if (email == null) {
            return;
        }
        sessions.findByPrincipalName(email).keySet().forEach(sessions::deleteById);
    }

    private static String clientIp() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            return attrs.getRequest().getRemoteAddr();
        }
        return null;
    }
}
