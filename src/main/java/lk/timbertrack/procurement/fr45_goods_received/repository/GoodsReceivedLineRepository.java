package lk.timbertrack.procurement.fr45_goods_received.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.procurement.fr45_goods_received.domain.GoodsReceivedLine;

/** Data access for procurement.goods_received_lines. Paging, sorting and filters come from {@link BaseRepository}. */
public interface GoodsReceivedLineRepository extends BaseRepository<GoodsReceivedLine> {
    /** Rows of one parent, oldest first. */
    List<GoodsReceivedLine> findByGrnIdOrderByIdAsc(Long grnId);
}
