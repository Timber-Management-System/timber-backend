package lk.timbertrack.useraccess.fr01_authentication.repository;

import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.useraccess.fr01_authentication.domain.PasswordResetToken;

/** Data access for auth.password_reset_tokens. Paging, sorting and filters come from {@link BaseRepository}. */
public interface PasswordResetTokenRepository extends BaseRepository<PasswordResetToken> {

}
