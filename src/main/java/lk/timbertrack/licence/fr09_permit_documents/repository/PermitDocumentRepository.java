package lk.timbertrack.licence.fr09_permit_documents.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.licence.fr09_permit_documents.domain.PermitDocument;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Data access for licence.permit_documents. Paging, sorting and filters come from {@link BaseRepository}. */
public interface PermitDocumentRepository extends BaseRepository<PermitDocument> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from PermitDocument d where d.id = :id")
    Optional<PermitDocument> lockById(@Param("id") Long id);
}
