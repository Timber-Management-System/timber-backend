package lk.timbertrack.finance.fr48_accounting_export.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.finance.fr48_accounting_export.domain.ExportRun;

/** Data access for finance.export_runs. Paging, sorting and filters come from {@link BaseRepository}. */
public interface ExportRunRepository extends BaseRepository<ExportRun> {

    List<ExportRun> findAllByOrderByCreatedAtDescIdDesc();

    Optional<ExportRun> findByIdempotencyKey(String idempotencyKey);

    /** Non-failed runs whose accounting period intersects [periodStart, periodEnd], newest first. */
    List<ExportRun> findByStatusNotAndPeriodStartLessThanEqualAndPeriodEndGreaterThanEqualOrderByCreatedAtDescIdDesc(
        String excludedStatus, LocalDate periodEnd, LocalDate periodStart);
}
