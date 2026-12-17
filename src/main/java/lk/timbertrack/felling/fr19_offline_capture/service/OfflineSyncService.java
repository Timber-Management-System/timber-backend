package lk.timbertrack.felling.fr19_offline_capture.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lk.timbertrack.businessrules.BusinessRuleCode;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.felling.fr16_felled_trees.api.dto.FelledTreeRequest;
import lk.timbertrack.felling.fr16_felled_trees.service.FelledTreeService;
import lk.timbertrack.felling.fr17_log_tags.api.dto.TimberLogRequest;
import lk.timbertrack.felling.fr17_log_tags.service.TimberLogService;
import lk.timbertrack.felling.fr19_offline_capture.api.dto.SyncRequest;
import lk.timbertrack.felling.fr19_offline_capture.api.dto.SyncResponse;
import lk.timbertrack.felling.fr19_offline_capture.domain.FieldSyncEntry;
import lk.timbertrack.felling.fr19_offline_capture.repository.FieldSyncEntryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * FR-19 POST /field-capture/sync. Each entry is applied on its own, through the normal FR-16 / FR-17 services, so their
 * checks (BR-01 quota, BR-03 traceability, BR-10 deadline) run exactly as for an online entry. One failing entry never
 * stops the others. The entry's client_uuid makes the call idempotent: an entry that was already handled returns
 * its stored result and is never applied twice. Server data is never overwritten: a clash is reported as CONFLICT.
 */
@Service
public class OfflineSyncService {

    public static final String SYNCED = "SYNCED";
    public static final String PENDING = "PENDING";
    public static final String FAILED = "FAILED";
    public static final String CONFLICT = "CONFLICT";
    public static final String QUOTA_HOLD = "QUOTA_HOLD";

    /** Error codes that mean the entry clashes with what the server already has. */
    private static final Set<String> CONFLICT_CODES = Set.of(PlatformErrorCode.VERSION_CONFLICT.name(),
            PlatformErrorCode.DATA_CONFLICT.name(), PlatformErrorCode.INVALID_STATUS.name());

    private static final int ERROR_MAX = 4000;
    private static final Logger log = LoggerFactory.getLogger(OfflineSyncService.class);

    private final FieldSyncEntryRepository entries;
    private final FelledTreeService felledTrees;
    private final TimberLogService logs;
    private final ObjectMapper json;
    private final Validator validator;
    private final TransactionTemplate eachOnItsOwn;

    public OfflineSyncService(FieldSyncEntryRepository entries, FelledTreeService felledTrees, TimberLogService logs, ObjectMapper json,
            Validator validator, PlatformTransactionManager transactions) {
        this.entries = entries;
        this.felledTrees = felledTrees;
        this.logs = logs;
        this.json = json;
        this.validator = validator;
        this.eachOnItsOwn = new TransactionTemplate(transactions);
        this.eachOnItsOwn.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** Not @Transactional on purpose: every entry commits (or fails) in its own transaction. */
    public SyncResponse sync(SyncRequest request) {
        Long me = CurrentUser.requireId();
        List<SyncResponse.Result> results = new ArrayList<>();
        for (SyncRequest.Entry in : request.entries()) {
            results.add(syncOne(in, request.deviceId(), me));
        }
        return new SyncResponse(count(results, SYNCED), count(results, PENDING), count(results, FAILED), count(results, CONFLICT),
                count(results, QUOTA_HOLD), results);
    }

    private static int count(List<SyncResponse.Result> results, String status) {
        return (int) results.stream().filter(r -> status.equals(r.status())).count();
    }

    // ---- one entry ----------------------------------------------------------------------------------------------

    private SyncResponse.Result syncOne(SyncRequest.Entry in, String deviceId, Long me) {
        Optional<FieldSyncEntry> stored = entries.findByClientUuid(in.clientUuid());
        if (stored.isPresent() && !stored.get().getUserId().equals(me)) {
            // Never show (or touch) another user's entry.
            return new SyncResponse.Result(in.clientUuid(), in.entityType(), CONFLICT, null, PlatformErrorCode.DATA_CONFLICT.name(),
                    "This clientUuid is already used by another entry", false);
        }
        if (stored.isPresent() && !PENDING.equals(stored.get().getStatus())) {
            return replay(stored.get());
        }
        Long entryId;
        if (stored.isPresent()) {
            entryId = stored.get().getId();           // a PENDING entry (waiting for its tree) is tried again
        } else {
            try {
                entryId = eachOnItsOwn.execute(tx -> claim(in, deviceId, me));
            } catch (DataIntegrityViolationException sameUuidAtTheSameTime) {
                return entries.findByClientUuid(in.clientUuid()).map(OfflineSyncService::replay)
                        .orElseThrow(() -> sameUuidAtTheSameTime);
            }
        }

        try {
            Long resultId = eachOnItsOwn.execute(tx -> {
                Long id = apply(in);
                FieldSyncEntry entry = entries.findById(entryId).orElseThrow();
                entry.setStatus(SYNCED);
                entry.setResultId(id);
                entry.setError(null);
                entries.saveAndFlush(entry);
                return id;
            });
            return new SyncResponse.Result(in.clientUuid(), in.entityType(), SYNCED, resultId, null, null, false);
        } catch (ParentNotSynced e) {
            return finish(entryId, in, PENDING, e.code, e.getMessage());
        } catch (ApiException e) {
            String code = e.getCode().name();
            String status = BusinessRuleCode.PERMIT_QUOTA_EXCEEDED.name().equals(code) ? QUOTA_HOLD
                    : CONFLICT_CODES.contains(code) ? CONFLICT : FAILED;
            return finish(entryId, in, status, code, e.getMessage());
        } catch (DataIntegrityViolationException e) {
            // For example the tree was already felled, or the entry was applied by another route.
            return finish(entryId, in, CONFLICT, PlatformErrorCode.DATA_CONFLICT.name(),
                    "The entry clashes with data already on the server");
        } catch (RuntimeException e) {
            log.warn("FR-19 sync entry {} ({}) failed", in.clientUuid(), in.entityType(), e);
            return finish(entryId, in, FAILED, PlatformErrorCode.INTERNAL_ERROR.name(), "The entry could not be applied");
        }
    }

    /** Stores the entry as PENDING before it is applied, so the same clientUuid can never be applied twice. */
    private Long claim(SyncRequest.Entry in, String deviceId, Long me) {
        FieldSyncEntry entry = new FieldSyncEntry();
        entry.setClientUuid(in.clientUuid());
        entry.setDeviceId(deviceId);
        entry.setUserId(me);
        entry.setEntityType(in.entityType());
        entry.setPayload(in.payload());
        entry.setStatus(PENDING);
        entry.setReceivedAt(Instant.now());
        return entries.saveAndFlush(entry).getId();
    }

    /** Stores a result that is not SYNCED, in a fresh transaction (the failed one was rolled back). */
    private SyncResponse.Result finish(Long entryId, SyncRequest.Entry in, String status, String code, String message) {
        eachOnItsOwn.executeWithoutResult(tx -> {
            FieldSyncEntry entry = entries.findById(entryId).orElseThrow();
            entry.setStatus(status);
            entry.setResultId(null);
            entry.setError(truncate(code + ": " + message));
            entries.saveAndFlush(entry);
        });
        return new SyncResponse.Result(in.clientUuid(), in.entityType(), status, null, code, message, false);
    }

    private static SyncResponse.Result replay(FieldSyncEntry stored) {
        String code = null;
        String message = null;
        if (stored.getError() != null) {
            int split = stored.getError().indexOf(": ");
            code = split < 0 ? null : stored.getError().substring(0, split);
            message = split < 0 ? stored.getError() : stored.getError().substring(split + 2);
        }
        return new SyncResponse.Result(stored.getClientUuid(), stored.getEntityType(), stored.getStatus(), stored.getResultId(), code,
                message, true);
    }

    private static String truncate(String text) {
        return text.length() <= ERROR_MAX ? text : text.substring(0, ERROR_MAX);
    }

    // ---- applying through FR-16 / FR-17 -------------------------------------------------------------------------

    private Long apply(SyncRequest.Entry in) {
        if (!in.payload().isObject()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "payload must be a JSON object");
        }
        ObjectNode payload = in.payload().deepCopy();
        return switch (in.entityType()) {
            case "FELLED_TREE" -> {
                payload.put("clientUuid", in.clientUuid().toString());   // the server row keeps the phone's id
                payload.remove("version");
                yield felledTrees.create(read(payload, FelledTreeRequest.class)).id();
            }
            case "LOG" -> {
                resolveFelledTree(payload);
                payload.remove("version");
                yield logs.create(read(payload, TimberLogRequest.class)).id();
            }
            default -> throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "entityType must be FELLED_TREE or LOG");
        };
    }

    /** A log captured offline points at its tree by the tree entry's clientUuid; swap it for the server id. */
    private void resolveFelledTree(ObjectNode payload) {
        JsonNode parent = payload.remove("felledTreeClientUuid");
        if (parent == null || parent.isNull() || payload.hasNonNull("felledTreeId")) {
            return;
        }
        UUID parentUuid;
        try {
            parentUuid = UUID.fromString(parent.asText());
        } catch (IllegalArgumentException e) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "felledTreeClientUuid is not a valid uuid");
        }
        FieldSyncEntry tree = entries.findByClientUuid(parentUuid)
                .filter(e -> "FELLED_TREE".equals(e.getEntityType()))
                .orElseThrow(() -> new ParentNotSynced("The felled tree " + parentUuid + " has not reached the server yet"));
        if (PENDING.equals(tree.getStatus())) {
            throw new ParentNotSynced("The felled tree " + parentUuid + " has not been synced yet");
        }
        if (!SYNCED.equals(tree.getStatus())) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                    "The felled tree " + parentUuid + " was not synced (" + tree.getStatus() + "), so this log has no tree");
        }
        payload.put("felledTreeId", tree.getResultId());
    }

    /** Turns the payload into the FR-16 / FR-17 request record and validates it like the controller would. */
    private <T> T read(ObjectNode payload, Class<T> type) {
        T request;
        try {
            request = json.treeToValue(payload, type);
        } catch (Exception e) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "payload does not match the " + type.getSimpleName() + " fields");
        }
        Set<ConstraintViolation<T>> problems = validator.validate(request, OnCreate.class);
        if (!problems.isEmpty()) {
            String text = problems.stream().sorted(Comparator.comparing(v -> v.getPropertyPath().toString()))
                    .map(v -> v.getPropertyPath() + " " + v.getMessage()).collect(Collectors.joining("; "));
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, text);
        }
        return request;
    }

    /** The log's tree is still on its way: keep the entry PENDING so the phone can send it again. */
    private static final class ParentNotSynced extends RuntimeException {
        private final String code = "PARENT_NOT_SYNCED";

        ParentNotSynced(String message) {
            super(message);
        }
    }
}
