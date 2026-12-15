package lk.timbertrack.useraccess.fr02_user_management.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.AdminResetPasswordRequest;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.OpenItemResponse;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.UserRequest;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.UserResponse;
import lk.timbertrack.useraccess.fr02_user_management.service.UserService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-02 User management: REST endpoints for auth.users.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/users")
@Tag(name = "FR-02 User management")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "List users", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<UserResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "Get one user")
    public UserResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.CREATE)
    @Operation(summary = "Create a user", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public UserResponse create(@Validated(OnCreate.class) @RequestBody UserRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Update a user", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public UserResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody UserRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/lock")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Lock a user account")
    public UserResponse lock(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.lock(id, body);
    }

    @PostMapping("/{id}/unlock")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Unlock a user account")
    public UserResponse unlock(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.unlock(id, body);
    }

    @PostMapping("/{id}/deactivate")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Deactivate a user (reason required; BR-09: users are never deleted)")
    public UserResponse deactivate(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.deactivate(id, body);
    }

    @PostMapping("/{id}/reactivate")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Reactivate a deactivated user")
    public UserResponse reactivate(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.reactivate(id, body);
    }

    @PostMapping("/{id}/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Reset a user's password: e-mail a code (link) or set a temporary password",
            description = "Optionally unlock the account and make the user change the password at the next sign-in.")
    public void resetPassword(@PathVariable Long id, @Validated @RequestBody AdminResetPasswordRequest body) {
        service.resetPassword(id, body);
    }

    @GetMapping("/{id}/open-items")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "Work still assigned to a user (shown before deactivation)")
    public List<OpenItemResponse> openItems(@PathVariable Long id) {
        return service.openItems(id);
    }

    @GetMapping("/{id}/roles")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "Role ids of one user")
    public List<Long> roles(@PathVariable Long id) {
        return service.roleIds(id);
    }

    @PutMapping("/{id}/roles")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Replace the roles of one user")
    public List<Long> setRoles(@PathVariable Long id, @RequestBody List<Long> roleIds) {
        return service.setRoles(id, roleIds);
    }
}
