package lk.timbertrack.site.fr13_protected_species.service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.site.fr13_protected_species.api.dto.ProtectedSpeciesEventRequest;
import lk.timbertrack.site.fr13_protected_species.api.dto.ProtectedSpeciesEventResponse;
import lk.timbertrack.site.fr13_protected_species.api.dto.ProtectedSpeciesRequest;
import lk.timbertrack.site.fr13_protected_species.api.dto.ProtectedSpeciesResponse;
import lk.timbertrack.site.fr13_protected_species.domain.ProtectedSpecies;
import lk.timbertrack.site.fr13_protected_species.domain.ProtectedSpeciesEvent;
import lk.timbertrack.site.fr13_protected_species.repository.ProtectedSpeciesEventRepository;
import lk.timbertrack.site.fr13_protected_species.repository.ProtectedSpeciesRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-13 Protected species: business logic for site.protected_species.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class ProtectedSpeciesService extends CrudService<ProtectedSpecies, ProtectedSpeciesRequest, ProtectedSpeciesResponse> {

    private static final Set<String> FILTERS = Set.of("speciesId", "legalRef", "category", "rule", "active");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "speciesId", "legalRef", "category", "rule", "active");
    private static final Set<String> SEARCH = Set.of("legalRef", "category");

    private final ProtectedSpeciesEventRepository protectedSpeciesEventRepository;

    public ProtectedSpeciesService(ProtectedSpeciesRepository repository, AuditService audit, ProtectedSpeciesEventRepository protectedSpeciesEventRepository) {
        super(repository, audit);
        this.protectedSpeciesEventRepository = protectedSpeciesEventRepository;
    }

    @Override
    protected String auditName() {
        return "site.protected_species";
    }

    @Override
    protected ProtectedSpecies newEntity() {
        return new ProtectedSpecies();
    }

    @Override
    protected void apply(ProtectedSpeciesRequest request, ProtectedSpecies entity) {
        ProtectedSpeciesMapper.apply(request, entity);
    }

    @Override
    protected ProtectedSpeciesResponse toResponse(ProtectedSpecies entity) {
        return ProtectedSpeciesMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(ProtectedSpeciesRequest request) {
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
    protected void beforeCreate(ProtectedSpecies e, ProtectedSpeciesRequest r) {
        // TODO(FR-13): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(ProtectedSpecies e, ProtectedSpeciesRequest r) {
        // TODO(FR-13): block changes that the current status does not allow (for example after approval).
    }


    /** site.protected_species_events rows under one protected_species row. */
    @Transactional(readOnly = true)
    public List<ProtectedSpeciesEventResponse> listEvents(Long id) {
        load(id);
        return protectedSpeciesEventRepository.findByProtectedSpeciesIdOrderByIdAsc(id).stream().map(ProtectedSpeciesEventMapper::toResponse).toList();
    }

    /** Adds one site.protected_species_events row under a protected_species row. */
    @Transactional
    public ProtectedSpeciesEventResponse addProtectedSpeciesEvent(Long id, ProtectedSpeciesEventRequest request) {
        load(id);
        // TODO(FR-13): check the parent's status allows new events and apply any business rule.
        ProtectedSpeciesEvent child = new ProtectedSpeciesEvent();
        ProtectedSpeciesEventMapper.apply(request, child);
        child.setProtectedSpeciesId(id);
        child.setByUser(CurrentUser.idOrNull());
        if (child.getAt() == null) {
            child.setAt(Instant.now());
        }
        child = protectedSpeciesEventRepository.saveAndFlush(child);
        ProtectedSpeciesEventResponse out = ProtectedSpeciesEventMapper.toResponse(child);
        audit.record("CREATE", "site.protected_species_events", child.getId(), null, out);
        return out;
    }
}
