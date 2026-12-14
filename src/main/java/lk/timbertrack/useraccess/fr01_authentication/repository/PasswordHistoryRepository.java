package lk.timbertrack.useraccess.fr01_authentication.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.useraccess.fr01_authentication.domain.PasswordHistory;

/** Data access for auth.password_history. Paging, sorting and filters come from {@link BaseRepository}. */
public interface PasswordHistoryRepository extends BaseRepository<PasswordHistory> {
    List<PasswordHistory> findTop5ByUserIdOrderByChangedAtDesc(Long userId);
}
