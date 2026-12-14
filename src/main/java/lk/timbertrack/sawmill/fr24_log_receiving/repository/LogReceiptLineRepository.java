package lk.timbertrack.sawmill.fr24_log_receiving.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sawmill.fr24_log_receiving.domain.LogReceiptLine;

/** Data access for sawmill.log_receipt_lines. Paging, sorting and filters come from {@link BaseRepository}. */
public interface LogReceiptLineRepository extends BaseRepository<LogReceiptLine> {
    /** Rows of one parent, oldest first. */
    List<LogReceiptLine> findByReceiptIdOrderByIdAsc(Long receiptId);
}
