package lk.timbertrack.useraccess.fr01_authentication.repository;

import java.util.Optional;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.useraccess.fr01_authentication.domain.Role;

/** Data access for auth.roles. Paging, sorting and filters come from {@link BaseRepository}. */
public interface RoleRepository extends BaseRepository<Role> {

    Optional<Role> findByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);
}
