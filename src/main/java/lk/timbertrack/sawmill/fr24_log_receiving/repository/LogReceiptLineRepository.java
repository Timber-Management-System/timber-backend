package lk.timbertrack.sawmill.fr24_log_receiving.repository;

import java.util.List;
import java.util.Optional;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sawmill.fr24_log_receiving.domain.LogReceiptLine;

/** Data access for sawmill.log_receipt_lines. */
public interface LogReceiptLineRepository extends BaseRepository<LogReceiptLine> {

    List<LogReceiptLine> findByReceiptIdAndVoidedFalseOrderByIdAsc(Long receiptId);

    boolean existsByLogIdAndVoidedFalse(Long logId);

    Optional<LogReceiptLine> findByIdAndReceiptId(Long id, Long receiptId);
}
