package lk.timbertrack.useraccess.fr01_authentication.repository;

import java.util.Optional;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.useraccess.fr01_authentication.domain.UserMfa;

/** Data access for auth.user_mfa (one row per user). Paging, sorting and filters come from {@link BaseRepository}. */
public interface UserMfaRepository extends BaseRepository<UserMfa> {

    Optional<UserMfa> findByUserId(Long userId);
}
