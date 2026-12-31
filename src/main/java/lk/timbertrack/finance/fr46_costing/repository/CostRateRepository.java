package lk.timbertrack.finance.fr46_costing.repository;

import java.time.LocalDate;

import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.finance.fr46_costing.domain.CostRate;

/** Data access for finance.cost_rates. Paging, sorting and filters come from {@link BaseRepository}. */
public interface CostRateRepository extends BaseRepository<CostRate> {

    boolean existsByRateTypeAndEffectiveFrom(
            String rateType,
            LocalDate effectiveFrom
    );

    boolean existsByRateTypeAndEffectiveFromAndIdNot(
            String rateType,
            LocalDate effectiveFrom,
            Long id
    );
}
