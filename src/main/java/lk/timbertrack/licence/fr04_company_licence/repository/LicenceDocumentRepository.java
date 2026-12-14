package lk.timbertrack.licence.fr04_company_licence.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.licence.fr04_company_licence.domain.LicenceDocument;

/** Data access for licence.licence_documents. Paging, sorting and filters come from {@link BaseRepository}. */
public interface LicenceDocumentRepository extends BaseRepository<LicenceDocument> {
    /** Rows of one parent, oldest first. */
    List<LicenceDocument> findByLicenceIdOrderByIdAsc(Long licenceId);
}
