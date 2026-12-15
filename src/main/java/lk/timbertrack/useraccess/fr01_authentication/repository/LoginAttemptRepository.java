package lk.timbertrack.useraccess.fr01_authentication.repository;

import java.time.Instant;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.useraccess.fr01_authentication.domain.LoginAttempt;

/** Data access for auth.login_attempts. Paging, sorting and filters come from {@link BaseRepository}. */
public interface LoginAttemptRepository extends BaseRepository<LoginAttempt> {

    long countByUserIdAndReasonAndAttemptedAtAfter(Long userId, String reason, Instant after);
}
