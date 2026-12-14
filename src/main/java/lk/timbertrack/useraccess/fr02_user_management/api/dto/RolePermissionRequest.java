package lk.timbertrack.useraccess.fr02_user_management.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one auth.role_permissions row under its parent. The parent id comes from the URL.
 */
public record RolePermissionRequest(
        @NotBlank(groups = OnCreate.class) @Size(max = 255) String area,
        Boolean canCreate,
        Boolean canRead,
        Boolean canUpdate,
        Boolean canApprove) {
}
