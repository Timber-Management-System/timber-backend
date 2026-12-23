package lk.timbertrack.finance.fr48_accounting_export.repository;

import java.util.Optional;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.finance.fr48_accounting_export.domain.AccountingConfig;

/** Data access for finance.accounting_config. Paging, sorting and filters come from {@link BaseRepository}. */
public interface AccountingConfigRepository extends BaseRepository<AccountingConfig> {

    Optional<AccountingConfig> findFirstByActiveTrueOrderByIdAsc();

    Optional<AccountingConfig> findFirstByOrderByIdAsc();
}
