package lk.timbertrack.useraccess.fr02_user_management.service;

import lk.timbertrack.useraccess.fr01_authentication.domain.RolePermission;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.RolePermissionRequest;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.RolePermissionResponse;

/** Plain Java mapping between RolePermission and its DTOs. Add a field here when you add a column. */
public final class RolePermissionMapper {

    private RolePermissionMapper() {
    }

    public static RolePermissionResponse toResponse(RolePermission e) {
        return new RolePermissionResponse(
                e.getId(),
                e.getRoleId(),
                e.getArea(),
                e.getCanCreate(),
                e.getCanRead(),
                e.getCanUpdate(),
                e.getCanApprove(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(RolePermissionRequest r, RolePermission e) {
        if (r.area() != null) {
            e.setArea(r.area());
        }
        if (r.canCreate() != null) {
            e.setCanCreate(r.canCreate());
        }
        if (r.canRead() != null) {
            e.setCanRead(r.canRead());
        }
        if (r.canUpdate() != null) {
            e.setCanUpdate(r.canUpdate());
        }
        if (r.canApprove() != null) {
            e.setCanApprove(r.canApprove());
        }
    }
}
