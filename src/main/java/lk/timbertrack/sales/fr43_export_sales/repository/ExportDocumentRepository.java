package lk.timbertrack.sales.fr43_export_sales.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sales.fr43_export_sales.domain.ExportDocument;

/** Data access for sales.export_documents. Paging, sorting and filters come from {@link BaseRepository}. */
public interface ExportDocumentRepository extends BaseRepository<ExportDocument> {
    /** Rows of one parent, oldest first. */
    List<ExportDocument> findByExportSaleIdOrderByIdAsc(Long exportSaleId);
}
