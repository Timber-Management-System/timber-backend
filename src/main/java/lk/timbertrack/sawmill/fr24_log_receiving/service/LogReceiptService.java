package lk.timbertrack.sawmill.fr24_log_receiving.service;

import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.sawmill.fr24_log_receiving.api.dto.LogReceiptLineRequest;
import lk.timbertrack.sawmill.fr24_log_receiving.api.dto.LogReceiptLineResponse;
import lk.timbertrack.sawmill.fr24_log_receiving.api.dto.LogReceiptRequest;
import lk.timbertrack.sawmill.fr24_log_receiving.api.dto.LogReceiptResponse;
import lk.timbertrack.sawmill.fr24_log_receiving.domain.LogReceipt;
import lk.timbertrack.sawmill.fr24_log_receiving.domain.LogReceiptLine;
import lk.timbertrack.sawmill.fr24_log_receiving.repository.LogReceiptLineRepository;
import lk.timbertrack.sawmill.fr24_log_receiving.repository.LogReceiptRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-24 Log receiving: business logic for sawmill.log_receipts.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class LogReceiptService extends CrudService<LogReceipt, LogReceiptRequest, LogReceiptResponse> {

    private static final Set<String> FILTERS = Set.of("receiptNo", "tripId", "yardLocationId", "receivedBy", "totalLogs", "status");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "receiptNo", "tripId", "yardLocationId", "receivedAt", "receivedBy", "totalLogs", "totalM3", "status");
    private static final Set<String> SEARCH = Set.of("receiptNo");

    private final ReferenceGenerator references;
    private final LogReceiptLineRepository logReceiptLineRepository;

    public LogReceiptService(LogReceiptRepository repository, AuditService audit, ReferenceGenerator references, LogReceiptLineRepository logReceiptLineRepository) {
        super(repository, audit);
        this.references = references;
        this.logReceiptLineRepository = logReceiptLineRepository;
    }

    @Override
    protected String auditName() {
        return "sawmill.log_receipts";
    }

    @Override
    protected LogReceipt newEntity() {
        return new LogReceipt();
    }

    @Override
    protected void apply(LogReceiptRequest request, LogReceipt entity) {
        LogReceiptMapper.apply(request, entity);
    }

    @Override
    protected LogReceiptResponse toResponse(LogReceipt entity) {
        return LogReceiptMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(LogReceiptRequest request) {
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
    protected void beforeCreate(LogReceipt e, LogReceiptRequest r) {
        // TODO(FR-24): add business checks for a new row here (see README.md in this folder).
        if (e.getReceiptNo() == null) {
            e.setReceiptNo(references.next("LR"));
        }
    }

    @Override
    protected void beforeUpdate(LogReceipt e, LogReceiptRequest r) {
        // TODO(FR-24): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Confirm receipt: BR-03 every line has a traceable log; set each log RECEIVED; post a RECEIPT stock movement per log (FR-31).
     * Status: DRAFT -> CONFIRMED.
     */
    @Transactional
    public LogReceiptResponse confirm(Long id, ActionRequest body) {
        // TODO(FR-24): call BR-03 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "confirm", Set.of("DRAFT"), "CONFIRMED", false, e -> { });
    }

    /** sawmill.log_receipt_lines rows under one log_receipts row. */
    @Transactional(readOnly = true)
    public List<LogReceiptLineResponse> listLines(Long id) {
        load(id);
        return logReceiptLineRepository.findByReceiptIdOrderByIdAsc(id).stream().map(LogReceiptLineMapper::toResponse).toList();
    }

    /** Adds one sawmill.log_receipt_lines row under a log_receipts row. */
    @Transactional
    public LogReceiptLineResponse addLogReceiptLine(Long id, LogReceiptLineRequest request) {
        load(id);
        // TODO(FR-24): check the parent's status allows new lines and apply any business rule.
        LogReceiptLine child = new LogReceiptLine();
        LogReceiptLineMapper.apply(request, child);
        child.setReceiptId(id);
        child = logReceiptLineRepository.saveAndFlush(child);
        LogReceiptLineResponse out = LogReceiptLineMapper.toResponse(child);
        audit.record("CREATE", "sawmill.log_receipt_lines", child.getId(), null, out);
        return out;
    }
}
