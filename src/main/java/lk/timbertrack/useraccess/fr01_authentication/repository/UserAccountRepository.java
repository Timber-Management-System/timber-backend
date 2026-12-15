package lk.timbertrack.useraccess.fr01_authentication.repository;

import java.util.Optional;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.useraccess.fr01_authentication.domain.UserAccount;

/** Data access for auth.users. Paging, sorting and filters come from {@link BaseRepository}. */
public interface UserAccountRepository extends BaseRepository<UserAccount> {

    Optional<UserAccount> findByEmailIgnoreCase(String email);

    Optional<UserAccount> findByEmployeeIdIgnoreCase(String employeeId);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByEmployeeIdIgnoreCaseAndIdNot(String employeeId, Long id);
}
