package lk.timbertrack.transport.fr21_delivery_notes.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.transport.fr21_delivery_notes.api.dto.DeliveryNoteRequest;
import lk.timbertrack.transport.fr21_delivery_notes.api.dto.DeliveryNoteResponse;
import lk.timbertrack.transport.fr21_delivery_notes.domain.DeliveryNote;
import lk.timbertrack.transport.fr21_delivery_notes.repository.DeliveryNoteRepository;
import org.springframework.stereotype.Service;

/**
 * FR-21 Delivery notes: business logic for transport.delivery_notes.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class DeliveryNoteService extends CrudService<DeliveryNote, DeliveryNoteRequest, DeliveryNoteResponse> {

    private static final Set<String> FILTERS = Set.of("noteNo", "tripId", "receivedBy", "receivedLogs", "fileId");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "noteNo", "tripId", "receivedBy", "receivedAt", "receivedM3", "receivedLogs", "fileId");
    private static final Set<String> SEARCH = Set.of("noteNo", "receivedBy");

    private final ReferenceGenerator references;

    public DeliveryNoteService(DeliveryNoteRepository repository, AuditService audit, ReferenceGenerator references) {
        super(repository, audit);
        this.references = references;
    }

    @Override
    protected String auditName() {
        return "transport.delivery_notes";
    }

    @Override
    protected DeliveryNote newEntity() {
        return new DeliveryNote();
    }

    @Override
    protected void apply(DeliveryNoteRequest request, DeliveryNote entity) {
        DeliveryNoteMapper.apply(request, entity);
    }

    @Override
    protected DeliveryNoteResponse toResponse(DeliveryNote entity) {
        return DeliveryNoteMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(DeliveryNoteRequest request) {
        return request.version();
    }

    @Override
    protected Set<String> filterFields() {
        return FILTERS;
    }

    @Override
    protected Set<String> sortFields() {
        return SORTS;
    }

    @Override
    protected Set<String> searchFields() {
        return SEARCH;
    }

    @Override
    protected void beforeCreate(DeliveryNote e, DeliveryNoteRequest r) {
        // TODO(FR-21): add business checks for a new row here (see README.md in this folder).
        if (e.getNoteNo() == null) {
            e.setNoteNo(references.next("DN"));
        }
    }

    @Override
    protected void beforeUpdate(DeliveryNote e, DeliveryNoteRequest r) {
        // TODO(FR-21): block changes that the current status does not allow (for example after approval).
    }


}
