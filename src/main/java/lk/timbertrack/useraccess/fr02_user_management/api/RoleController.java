package lk.timbertrack.useraccess.fr02_user_management.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.RolePermissionRequest;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.RolePermissionResponse;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.RoleRequest;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.RoleResponse;
import lk.timbertrack.useraccess.fr02_user_management.service.RoleService;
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
 * FR-02 User management: REST endpoints for auth.roles.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/roles")
@Tag(name = "FR-02 User management")
public class RoleController {

    private final RoleService service;

    public RoleController(RoleService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "List roles", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<RoleResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "Get one role")
    public RoleResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.CREATE)
    @Operation(summary = "Create a role", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public RoleResponse create(@Validated(OnCreate.class) @RequestBody RoleRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Update a role", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public RoleResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody RoleRequest request) {
        return service.update(id, request);
    }

    @GetMapping("/{id}/permissions")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "List the permissions of one role")
    public List<RolePermissionResponse> listPermissions(@PathVariable Long id) {
        return service.listPermissions(id);
    }

    @PostMapping("/{id}/permissions")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Add a row to the permissions of one role")
    public RolePermissionResponse addRolePermission(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody RolePermissionRequest request) {
        return service.addRolePermission(id, request);
    }

    @PutMapping("/{id}/permissions")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Set the permissions of a role",
            description = "Body: a list of { area, canCreate, canRead, canUpdate, canApprove }. Listed areas are set (missing flags = false); "
                    + "other areas keep their rights. The Administrator role cannot be changed. Applies at the user's next sign-in.")
    public List<RolePermissionResponse> setPermissions(@PathVariable Long id, @RequestBody List<RolePermissionRequest> request) {
        return service.setPermissions(id, request);
    }
}
