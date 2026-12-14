package lk.timbertrack.site.fr10_site_lot.service;

import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.site.fr10_site_lot.api.dto.LotRequest;
import lk.timbertrack.site.fr10_site_lot.api.dto.LotResponse;
import lk.timbertrack.site.fr10_site_lot.api.dto.SiteRequest;
import lk.timbertrack.site.fr10_site_lot.api.dto.SiteResponse;
import lk.timbertrack.site.fr10_site_lot.domain.Lot;
import lk.timbertrack.site.fr10_site_lot.domain.Site;
import lk.timbertrack.site.fr10_site_lot.repository.LotRepository;
import lk.timbertrack.site.fr10_site_lot.repository.SiteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-10 Site and lot: business logic for site.sites.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class SiteService extends CrudService<Site, SiteRequest, SiteResponse> {

    private static final Set<String> FILTERS = Set.of("siteCode", "name", "district", "gnDivision", "ownership", "status");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "siteCode", "name", "district", "gnDivision", "ownership", "areaHa", "latitude", "longitude", "status");
    private static final Set<String> SEARCH = Set.of("siteCode", "name", "district");

    private final LotRepository lotRepository;

    public SiteService(SiteRepository repository, AuditService audit, LotRepository lotRepository) {
        super(repository, audit);
        this.lotRepository = lotRepository;
    }

    @Override
    protected String auditName() {
        return "site.sites";
    }

    @Override
    protected Site newEntity() {
        return new Site();
    }

    @Override
    protected void apply(SiteRequest request, Site entity) {
        SiteMapper.apply(request, entity);
    }

    @Override
    protected SiteResponse toResponse(Site entity) {
        return SiteMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(SiteRequest request) {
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
    protected void beforeCreate(Site e, SiteRequest r) {
        // TODO(FR-10): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(Site e, SiteRequest r) {
        // TODO(FR-10): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Close a site when work is finished.
     * Status: ACTIVE / SURVEY_PENDING / QUOTA_USED -> CLOSED.
     */
    @Transactional
    public SiteResponse close(Long id, ActionRequest body) {
        // TODO(FR-10): add any extra checks this step needs.
        return transition(id, body, "close", Set.of("ACTIVE", "SURVEY_PENDING", "QUOTA_USED"), "CLOSED", false, e -> { });
    }

    /** site.lots rows under one sites row. */
    @Transactional(readOnly = true)
    public List<LotResponse> listLots(Long id) {
        load(id);
        return lotRepository.findBySiteIdOrderByIdAsc(id).stream().map(LotMapper::toResponse).toList();
    }

    /** Adds one site.lots row under a sites row. */
    @Transactional
    public LotResponse addLot(Long id, LotRequest request) {
        load(id);
        // TODO(FR-10): check the parent's status allows new lots and apply any business rule.
        Lot child = new Lot();
        LotMapper.apply(request, child);
        child.setSiteId(id);
        child = lotRepository.saveAndFlush(child);
        LotResponse out = LotMapper.toResponse(child);
        audit.record("CREATE", "site.lots", child.getId(), null, out);
        return out;
    }
}
