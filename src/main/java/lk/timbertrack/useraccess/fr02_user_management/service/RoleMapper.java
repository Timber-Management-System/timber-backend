package lk.timbertrack.useraccess.fr02_user_management.service;

import lk.timbertrack.useraccess.fr01_authentication.domain.Role;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.RoleRequest;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.RoleResponse;

/** Plain Java mapping between Role and its DTOs. Add a field here when you add a column. */
public final class RoleMapper {

    private RoleMapper() {
    }

    public static RoleResponse toResponse(Role e) {
        return new RoleResponse(
                e.getId(),
                e.getCode(),
                e.getName(),
                e.getDescription(),
                e.getIsSystem(),
                e.getActive(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(RoleRequest r, Role e) {
        if (r.code() != null) {
            e.setCode(r.code());
        }
        if (r.name() != null) {
            e.setName(r.name());
        }
        if (r.description() != null) {
            e.setDescription(r.description());
        }
        if (r.active() != null) {
            e.setActive(r.active());
        }
    }
}
