package lk.timbertrack.sawmill.fr26_production_output.service;

import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.error.ApiException;
import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.sawmill.fr26_production_output.api.dto.ProductionOutputLineRequest;
import lk.timbertrack.sawmill.fr26_production_output.api.dto.ProductionOutputLineResponse;
import lk.timbertrack.sawmill.fr26_production_output.api.dto.ProductionOutputRequest;
import lk.timbertrack.sawmill.fr26_production_output.api.dto.ProductionOutputResponse;
import lk.timbertrack.sawmill.fr26_production_output.api.dto.ProductionWastageRequest;
import lk.timbertrack.sawmill.fr26_production_output.api.dto.ProductionWastageResponse;
import lk.timbertrack.sawmill.fr26_production_output.domain.ProductionOutput;
import lk.timbertrack.sawmill.fr26_production_output.domain.ProductionOutputLine;
import lk.timbertrack.sawmill.fr26_production_output.domain.ProductionWastage;
import lk.timbertrack.sawmill.fr26_production_output.repository.ProductionOutputLineRepository;
import lk.timbertrack.sawmill.fr26_production_output.repository.ProductionOutputRepository;
import lk.timbertrack.sawmill.fr26_production_output.repository.ProductionWastageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-26 Production output: business logic for sawmill.production_outputs.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class ProductionOutputService extends CrudService<ProductionOutput, ProductionOutputRequest, ProductionOutputResponse> {

    private static final Set<String> FILTERS = Set.of("outputNo", "orderId", "batchNo", "producedOn", "shift", "status");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "outputNo", "orderId", "batchNo", "producedOn", "shift", "totalM3", "recoveryPct", "status");
    private static final Set<String> SEARCH = Set.of("outputNo", "batchNo");

    private final ReferenceGenerator references;
    private final ProductionOutputLineRepository productionOutputLineRepository;
    private final ProductionWastageRepository productionWastageRepository;

    public ProductionOutputService(ProductionOutputRepository repository, AuditService audit, ReferenceGenerator references, ProductionOutputLineRepository productionOutputLineRepository, ProductionWastageRepository productionWastageRepository) {
        super(repository, audit);
        this.references = references;
        this.productionOutputLineRepository = productionOutputLineRepository;
        this.productionWastageRepository = productionWastageRepository;
    }

    @Override
    protected String auditName() {
        return "sawmill.production_outputs";
    }

    @Override
    protected ProductionOutput newEntity() {
        return new ProductionOutput();
    }

    @Override
    protected void apply(ProductionOutputRequest request, ProductionOutput entity) {
        ProductionOutputMapper.apply(request, entity);
    }

    @Override
    protected ProductionOutputResponse toResponse(ProductionOutput entity) {
        return ProductionOutputMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(ProductionOutputRequest request) {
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
    protected void beforeCreate(ProductionOutput e, ProductionOutputRequest r) {
        // TODO(FR-26): add business checks for a new row here (see README.md in this folder).
        if (e.getOutputNo() == null) {
            e.setOutputNo(references.next("OUT"));
        }
    }

    @Override
    protected void beforeUpdate(ProductionOutput e, ProductionOutputRequest r) {
        requireNotPosted(e);
    }

    /**
     * Save the output for review.
     * Status: DRAFT -> SAVED.
     */
    @Transactional
    public ProductionOutputResponse save(Long id, ActionRequest body) {
        // TODO(FR-26): add any extra checks this step needs.
        return transition(id, body, "save", Set.of("DRAFT"), "SAVED", false, e -> { });
    }

    /**
     * Post to stock: BR-14 input = output + wastage within tolerance; create stock_items and PRODUCTION movements (FR-31).
     * Status: SAVED -> POSTED.
     */
    @Transactional
    public ProductionOutputResponse post(Long id, ActionRequest body) {
        // TODO(FR-26): call BR-14 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "post", Set.of("SAVED"), "POSTED", false, e -> { });
    }

    /** sawmill.production_output_lines rows under one production_outputs row. */
    @Transactional(readOnly = true)
    public List<ProductionOutputLineResponse> listLines(Long id) {
        load(id);
        return productionOutputLineRepository.findByOutputIdOrderByIdAsc(id).stream().map(ProductionOutputLineMapper::toResponse).toList();
    }

    /** Adds one sawmill.production_output_lines row under a production_outputs row. */
    @Transactional
    public ProductionOutputLineResponse addProductionOutputLine(Long id, ProductionOutputLineRequest request) {
        requireNotPosted(load(id));
        ProductionOutputLine child = new ProductionOutputLine();
        ProductionOutputLineMapper.apply(request, child);
        child.setOutputId(id);
        child = productionOutputLineRepository.saveAndFlush(child);
        ProductionOutputLineResponse out = ProductionOutputLineMapper.toResponse(child);
        audit.record("CREATE", "sawmill.production_output_lines", child.getId(), null, out);
        return out;
    }

    /** sawmill.production_wastage rows under one production_outputs row. */
    @Transactional(readOnly = true)
    public List<ProductionWastageResponse> listWastage(Long id) {
        load(id);
        return productionWastageRepository.findByOutputIdOrderByIdAsc(id).stream().map(ProductionWastageMapper::toResponse).toList();
    }

    /** Adds one sawmill.production_wastage row under a production_outputs row. */
    @Transactional
    public ProductionWastageResponse addProductionWastage(Long id, ProductionWastageRequest request) {
        requireNotPosted(load(id));
        ProductionWastage child = new ProductionWastage();
        ProductionWastageMapper.apply(request, child);
        child.setOutputId(id);
        child = productionWastageRepository.saveAndFlush(child);
        ProductionWastageResponse out = ProductionWastageMapper.toResponse(child);
        audit.record("CREATE", "sawmill.production_wastage", child.getId(), null, out);
        return out;
    }

    private static void requireNotPosted(ProductionOutput output) {
        if ("POSTED".equals(output.getStatus())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Re-open the output before changing it.");
        }
    }
}
