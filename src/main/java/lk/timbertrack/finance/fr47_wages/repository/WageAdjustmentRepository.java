package lk.timbertrack.finance.fr47_wages.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.finance.fr47_wages.domain.WageAdjustment;

/** Data access for finance.wage_adjustments. Paging, sorting and filters come from {@link BaseRepository}. */
public interface WageAdjustmentRepository extends BaseRepository<WageAdjustment> {
    /** Rows of one parent, oldest first. */
    List<WageAdjustment> findByWageRecordIdOrderByIdAsc(Long wageRecordId);
}
