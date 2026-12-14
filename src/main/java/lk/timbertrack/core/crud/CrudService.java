package lk.timbertrack.core.crud;

import lk.timbertrack.businessrules.br07_maker_checker.MakerCheckerRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.core.persistence.HasApproval;
import lk.timbertrack.core.persistence.HasStatus;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;

/**
 * Shared list / get / create / update / workflow logic. Every generated FR service extends this, so all
 * modules behave the same: 1-based paging, filters, version check (409), audit log, no delete (BR-09).
 *
 * @param <E> entity
 * @param <Q> request DTO (create and update)
 * @param <R> response DTO
 */
public abstract class CrudService<E extends BaseEntity, Q, R> {

    protected final BaseRepository<E> repository;
    protected final AuditService audit;

    protected CrudService(BaseRepository<E> repository, AuditService audit) {
        this.repository = repository;
        this.audit = audit;
    }

    /** schema.table, used as entity_type in the audit log. */
    protected abstract String auditName();

    protected abstract E newEntity();

    protected abstract void apply(Q request, E entity);

    protected abstract R toResponse(E entity);

    protected abstract Long versionOf(Q request);

    /** Query parameters allowed as "field=value" filters. Unknown parameters are ignored. */
    protected Set<String> filterFields() {
        return Set.of();
    }

    /** Fields allowed in sort=field,dir. */
    protected Set<String> sortFields() {
        return Set.of("id", "createdAt", "updatedAt");
    }

    /** Text fields searched by q=... */
    protected Set<String> searchFields() {
        return Set.of();
    }

    /** Extra condition every query gets (for example "only my rows"). null means none. */
    protected Specification<E> scope() {
        return null;
    }

    protected void beforeCreate(E entity, Q request) {
    }

    protected void afterCreate(E entity, Q request) {
    }

    protected void beforeUpdate(E entity, Q request) {
    }

    @Transactional(readOnly = true)
    public PageResponse<R> list(PageQuery query, Map<String, String> params) {
        PageQuery q = query == null ? PageQuery.defaults() : query;
        List<Specification<E>> parts = new ArrayList<>();
        Specification<E> scope = scope();
        if (scope != null) {
            parts.add(scope);
        }
        if (params != null) {
            for (Map.Entry<String, String> p : params.entrySet()) {
                if (PageQuery.RESERVED.contains(p.getKey()) || p.getValue() == null || p.getValue().isBlank()) {
                    continue;
                }
                if (filterFields().contains(p.getKey())) {
                    parts.add(GenericSpecs.equalTo(p.getKey(), p.getValue()));
                }
            }
        }
        if (q.q() != null && !q.q().isBlank() && !searchFields().isEmpty()) {
            parts.add(GenericSpecs.search(searchFields(), q.q()));
        }
        Page<E> page = repository.findAll(GenericSpecs.all(parts),
                PageRequest.of(q.pageIndex(), q.size(), q.toSort(sortFields())));
        return new PageResponse<>(page.getContent().stream().map(this::toResponse).toList(),
                q.pageNumber(), q.size(), page.getTotalElements());
    }

    @Transactional(readOnly = true)
    public R get(Long id) {
        return toResponse(load(id));
    }

    @Transactional
    public R create(Q request) {
        E entity = newEntity();
        apply(request, entity);
        beforeCreate(entity, request);
        E saved = repository.saveAndFlush(entity);
        afterCreate(saved, request);
        R out = toResponse(saved);
        audit.record("CREATE", auditName(), saved.getId(), null, out);
        return out;
    }

    @Transactional
    public R update(Long id, Q request) {
        E entity = load(id);
        checkVersion(entity, versionOf(request));
        R before = toResponse(entity);
        apply(request, entity);
        beforeUpdate(entity, request);
        E saved = repository.saveAndFlush(entity);
        R out = toResponse(saved);
        audit.record("UPDATE", auditName(), saved.getId(), before, out);
        return out;
    }

    /**
     * Moves a record from one of {@code from} to {@code to}. Checks the version, the current status and,
     * for approvals, BR-07 (the creator cannot approve). Writes an audit row with the reason.
     */
    protected R transition(Long id, ActionRequest body, String verb, Set<String> from, String to, boolean approval,
            Consumer<E> change) {
        E entity = load(id);
        checkVersion(entity, body.version());
        if (!(entity instanceof HasStatus withStatus)) {
            throw new IllegalStateException(auditName() + " has no status column");
        }
        String old = withStatus.getStatus();
        if (!from.contains(old)) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS,
                    "Cannot " + verb + " when the status is " + old + ". Allowed from: " + String.join(", ", new TreeSet<>(from)));
        }
        if (approval) {
            if (!(entity instanceof HasApproval withApproval)) {
                throw new IllegalStateException(auditName() + " has no approved_by column");
            }
            Long me = CurrentUser.requireId();
            MakerCheckerRule.check(entity.getCreatedBy(), me);
            withApproval.setApprovedBy(me);
            withApproval.recordApprovedAt(Instant.now());
        }
        if (change != null) {
            change.accept(entity);
        }
        withStatus.setStatus(to);
        E saved = repository.saveAndFlush(entity);
        Map<String, Object> oldValue = new LinkedHashMap<>();
        oldValue.put("status", old);
        Map<String, Object> newValue = new LinkedHashMap<>();
        newValue.put("status", to);
        if (body.reason() != null) {
            newValue.put("reason", body.reason());
        }
        audit.record(verb.toUpperCase(Locale.ROOT).replace('-', '_'), auditName(), saved.getId(), oldValue, newValue);
        return toResponse(saved);
    }

    /** Loads a row (inside the scope) or throws 404. */
    protected E load(Long id) {
        Specification<E> byId = (root, query, cb) -> cb.equal(root.get("id"), id);
        Specification<E> scope = scope();
        Optional<E> found = scope == null ? repository.findById(id) : repository.findOne(GenericSpecs.all(List.of(byId, scope)));
        return found.orElseThrow(() -> new NotFoundException(auditName(), id));
    }

    /** 409 VERSION_CONFLICT when the client saw an older version. */
    protected void checkVersion(E entity, Long version) {
        if (version == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "version is required");
        }
        if (!version.equals(entity.getVersion())) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT, "This record was changed by someone else (you have version "
                    + version + ", the current version is " + entity.getVersion() + "). Reload it and try again.");
        }
    }

    /** Use in actions that need a reason (reject, cancel, void ...). */
    protected void requireReason(ActionRequest body) {
        if (body.reason() == null || body.reason().isBlank()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "A reason is required for this action");
        }
    }
}
