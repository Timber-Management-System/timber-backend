package lk.timbertrack.useraccess.fr01_authentication.repository;

import java.util.List;
import java.util.Optional;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.useraccess.fr01_authentication.domain.RolePermission;

/** Data access for auth.role_permissions. Paging, sorting and filters come from {@link BaseRepository}. */
public interface RolePermissionRepository extends BaseRepository<RolePermission> {

    /** Rows of one parent, oldest first. */
    List<RolePermission> findByRoleIdOrderByIdAsc(Long roleId);

    Optional<RolePermission> findByRoleIdAndArea(Long roleId, String area);
}
