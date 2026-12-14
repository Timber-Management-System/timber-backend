package lk.timbertrack.sales.fr38_dispatch.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sales.fr38_dispatch.domain.DispatchLine;

/** Data access for sales.dispatch_lines. Paging, sorting and filters come from {@link BaseRepository}. */
public interface DispatchLineRepository extends BaseRepository<DispatchLine> {
    /** Rows of one parent, oldest first. */
    List<DispatchLine> findByDispatchIdOrderByIdAsc(Long dispatchId);
}
