package lk.timbertrack.finance.fr48_accounting_export.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.finance.fr48_accounting_export.domain.AccountMapping;

/** Data access for finance.account_mappings. Paging, sorting and filters come from {@link BaseRepository}. */
public interface AccountMappingRepository extends BaseRepository<AccountMapping> {

    /** Rows of one parent, oldest first. */
    List<AccountMapping> findByConfigIdOrderByIdAsc(Long configId);

    /** Active rows of one parent, oldest first. */
    List<AccountMapping> findByConfigIdAndActiveTrueOrderByIdAsc(Long configId);

    boolean existsByConfigIdAndSourceTypeIgnoreCase(Long configId, String sourceType);

    boolean existsByConfigIdAndSourceTypeIgnoreCaseAndIdNot(Long configId, String sourceType, Long id);

    boolean existsByConfigIdAndAccountCodeIgnoreCase(Long configId, String accountCode);

    boolean existsByConfigIdAndAccountCodeIgnoreCaseAndIdNot(Long configId, String accountCode, Long id);
}
