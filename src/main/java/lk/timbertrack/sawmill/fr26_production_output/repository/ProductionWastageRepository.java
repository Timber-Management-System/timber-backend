package lk.timbertrack.sawmill.fr26_production_output.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sawmill.fr26_production_output.domain.ProductionWastage;

/** Data access for sawmill.production_wastage. Paging, sorting and filters come from {@link BaseRepository}. */
public interface ProductionWastageRepository extends BaseRepository<ProductionWastage> {
    /** Rows of one parent, oldest first. */
    List<ProductionWastage> findByOutputIdOrderByIdAsc(Long outputId);
}
