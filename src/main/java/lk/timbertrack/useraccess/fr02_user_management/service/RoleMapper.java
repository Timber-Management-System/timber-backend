package lk.timbertrack.useraccess.fr02_user_management.service;

import lk.timbertrack.useraccess.fr01_authentication.domain.Role;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.RoleRequest;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.RoleResponse;

/** Plain Java mapping between Role and its DTOs. Add a field here when you add a column. */
public final class RoleMapper {

    private RoleMapper() {
    }

    public static RoleResponse toResponse(Role e, long userCount) {
        return new RoleResponse(
                e.getId(),
                e.getCode(),
                e.getName(),
                e.getDescription(),
                e.getIsSystem(),
                e.getActive(),
                e.getMfaRequired(),
                e.getExternal(),
                userCount,
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). The code is set by the service. */
    public static void apply(RoleRequest r, Role e) {
        if (r.name() != null) {
            e.setName(r.name().trim());
        }
        if (r.description() != null) {
            e.setDescription(r.description());
        }
        if (r.active() != null) {
            e.setActive(r.active());
        }
        if (r.mfaRequired() != null) {
            e.setMfaRequired(r.mfaRequired());
        }
        if (r.external() != null) {
            e.setExternal(r.external());
        }
    }
}
