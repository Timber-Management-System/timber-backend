package lk.timbertrack.useraccess.fr01_authentication.repository;

import java.util.List;
import java.util.Optional;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.useraccess.fr01_authentication.domain.PasswordResetToken;

/** Data access for auth.password_reset_tokens. Paging, sorting and filters come from {@link BaseRepository}. */
public interface PasswordResetTokenRepository extends BaseRepository<PasswordResetToken> {

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    List<PasswordResetToken> findByUserIdAndUsedAtIsNull(Long userId);
}
