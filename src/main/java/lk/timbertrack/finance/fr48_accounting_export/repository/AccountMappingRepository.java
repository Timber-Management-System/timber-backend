package lk.timbertrack.finance.fr48_accounting_export.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.finance.fr48_accounting_export.domain.AccountMapping;

/** Data access for finance.account_mappings. Paging, sorting and filters come from {@link BaseRepository}. */
public interface AccountMappingRepository extends BaseRepository<AccountMapping> {
    /** Rows of one parent, oldest first. */
    List<AccountMapping> findByConfigIdOrderByIdAsc(Long configId);
}
