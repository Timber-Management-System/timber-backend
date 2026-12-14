package lk.timbertrack.sawmill.fr27_machine_usage.repository;

import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sawmill.fr27_machine_usage.domain.Machine;

/** Data access for sawmill.machines. Paging, sorting and filters come from {@link BaseRepository}. */
public interface MachineRepository extends BaseRepository<Machine> {

}
