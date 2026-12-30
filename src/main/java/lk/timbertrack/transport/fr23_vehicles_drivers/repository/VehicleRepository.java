package lk.timbertrack.transport.fr23_vehicles_drivers.repository;

import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.transport.fr23_vehicles_drivers.domain.Vehicle;

/** Data access for transport.vehicles. Paging, sorting and filters come from {@link BaseRepository}. */
public interface VehicleRepository extends BaseRepository<Vehicle> {
    boolean existsByRegNoIgnoreCase(String regNo);

    boolean existsByRegNoIgnoreCaseAndIdNot(String regNo, Long id);
}
