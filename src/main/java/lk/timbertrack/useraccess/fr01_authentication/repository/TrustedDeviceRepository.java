package lk.timbertrack.useraccess.fr01_authentication.repository;

import java.util.Optional;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.useraccess.fr01_authentication.domain.TrustedDevice;

/** Data access for auth.trusted_devices. Paging, sorting and filters come from {@link BaseRepository}. */
public interface TrustedDeviceRepository extends BaseRepository<TrustedDevice> {

    Optional<TrustedDevice> findFirstByUserIdAndDeviceHashAndRevokedFalse(Long userId, String deviceHash);
}
