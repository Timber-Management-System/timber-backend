package lk.timbertrack.sawmill.fr26_production_output.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sawmill.fr26_production_output.domain.ProductionOutputLine;

/** Data access for sawmill.production_output_lines. Paging, sorting and filters come from {@link BaseRepository}. */
public interface ProductionOutputLineRepository extends BaseRepository<ProductionOutputLine> {
    /** Rows of one parent, oldest first. */
    List<ProductionOutputLine> findByOutputIdOrderByIdAsc(Long outputId);
}
