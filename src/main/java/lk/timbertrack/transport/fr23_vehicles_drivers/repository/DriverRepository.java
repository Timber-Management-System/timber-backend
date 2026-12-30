package lk.timbertrack.transport.fr23_vehicles_drivers.repository;

import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.transport.fr23_vehicles_drivers.domain.Driver;

/** Data access for transport.drivers. Paging, sorting and filters come from {@link BaseRepository}. */
public interface DriverRepository extends BaseRepository<Driver> {
    boolean existsByDriverCodeIgnoreCase(String driverCode);

    boolean existsByDriverCodeIgnoreCaseAndIdNot(String driverCode, Long id);

    boolean existsByLicenceNoIgnoreCase(String licenceNo);

    boolean existsByLicenceNoIgnoreCaseAndIdNot(String licenceNo, Long id);
}
