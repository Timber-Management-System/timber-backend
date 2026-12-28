package lk.timbertrack.felling.fr19_offline_capture.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lk.timbertrack.admin.fr56_notifications.service.NotificationService;
import lk.timbertrack.admin.fr57_master_data.service.ProtectedAttemptLog;
import lk.timbertrack.businessrules.BusinessRuleCode;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.felling.fr16_felled_trees.api.dto.FelledTreeRequest;
import lk.timbertrack.felling.fr16_felled_trees.service.FelledTreeService;
import lk.timbertrack.felling.fr17_log_tags.api.dto.TimberLogRequest;
import lk.timbertrack.felling.fr17_log_tags.service.TimberLogService;
import lk.timbertrack.felling.fr19_offline_capture.api.dto.CaptureEntryRequest;
import lk.timbertrack.felling.fr19_offline_capture.api.dto.CaptureOutcome;
import lk.timbertrack.felling.fr19_offline_capture.api.dto.ResolveConflictRequest;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.FellingEntryInput;
import lk.timbertrack.licence.fr06_quota_tracking.service.QuotaErrorCode;
import lk.timbertrack.licence.fr06_quota_tracking.service.QuotaService;
import lk.timbertrack.site.fr11_tree_survey.api.dto.TreeInput;
import lk.timbertrack.site.fr11_tree_survey.api.dto.TreeView;
import lk.timbertrack.site.fr11_tree_survey.service.TreeSurveyService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * FR-19 entries sent one by one from the offline capture page (POST /field-capture/entries).
 *
 * <ul>
 *   <li>TREE_SURVEY: a new tree through FR-11 (waits for approval in FR-12; a protected species is saved as PROTECTED, BR-02).</li>
 *   <li>FELLING_LOG: a log cut from an APPROVED tree. The first log of a tree records the felling (FR-16) on the lot's open
 *       work order; every log is recorded against the permit quota through FR-06 (BR-01) and saved through FR-17 with the
 *       phone's log id. Over the quota it is held (QUOTA_HOLD) and nothing is saved.</li>
 *   <li>LOG_TAG: the QR tag printed for a log.</li>
 * </ul>
 * Idempotent by the phone's entry id: a stored answer is returned again and never applied twice. Server data is never
 * overwritten by a sync: a log or tag that is already there with other values is a CONFLICT for a person to decide.
 * Each entry is applied in its own transaction; an error leaves nothing behind but the FAILED entry row.
 */
@Service
public class FieldCaptureService {

    static final String TABLE = "felling.field_sync_entries";
    private static final String PENDING = "PENDING";
    private static final String FAILED = "FAILED";
    private static final Set<String> ANSWERED = Set.of(CaptureOutcome.SYNCED, CaptureOutcome.CONFLICT, CaptureOutcome.QUOTA_HOLD);
    private static final Set<String> OVER_QUOTA = Set.of(QuotaErrorCode.QUOTA_EXCEEDED.name(), QuotaErrorCode.QUOTA_EXHAUSTED.name());
    private static final Set<String> FELLABLE = Set.of("APPROVED", "FELLED");
    private static final int ERROR_MAX = 4000;

    private final NamedParameterJdbcTemplate jdbc;
    private final ObjectMapper json;
    private final TreeSurveyService trees;
    private final FelledTreeService felledTrees;
    private final TimberLogService logs;
    private final QuotaService quota;
    private final NotificationService notifications;
    private final AuditService audit;
    private final TransactionTemplate eachOnItsOwn;
    private final ProtectedAttemptLog attempts;

    public FieldCaptureService(NamedParameterJdbcTemplate jdbc, ObjectMapper json, TreeSurveyService trees, FelledTreeService felledTrees,
            TimberLogService logs, QuotaService quota, NotificationService notifications, AuditService audit,
            PlatformTransactionManager transactions, ProtectedAttemptLog attempts) {
        this.attempts = attempts;
        this.jdbc = jdbc;
        this.json = json;
        this.trees = trees;
        this.felledTrees = felledTrees;
        this.logs = logs;
        this.quota = quota;
        this.notifications = notifications;
        this.audit = audit;
        this.eachOnItsOwn = new TransactionTemplate(transactions);
        this.eachOnItsOwn.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    // ---- receive one entry --------------------------------------------------------------------------------------

    /** Not @Transactional on purpose: the entry row is claimed, applied and answered in separate transactions. */
    public CaptureOutcome receive(CaptureEntryRequest in) {
        Long me = CurrentUser.requireId();
        UUID uuid = clientUuid(in.clientId());
        Optional<Stored> stored = find(uuid);
        if (stored.isPresent() && !me.equals(stored.get().userId())) {
            throw new ApiException(PlatformErrorCode.DATA_CONFLICT, "This entry id is already used by another user's entry");
        }
        if (stored.isPresent() && ANSWERED.contains(stored.get().status()) && stored.get().outcome() != null) {
            return stored.get().outcome();                                    // a retried send: the same answer again
        }
        Long entryId;
        if (stored.isPresent()) {
            entryId = stored.get().id();                                      // PENDING or FAILED: try again
        } else {
            try {
                entryId = eachOnItsOwn.execute(tx -> claim(uuid, in, me));
            } catch (DuplicateKeyException sameEntryAtTheSameTime) {
                return find(uuid).map(Stored::outcome).orElseThrow(() -> sameEntryAtTheSameTime);
            }
        }

        try {
            return eachOnItsOwn.execute(tx -> {
                Applied applied = apply(in);
                answer(entryId, applied.outcome(), applied.resultId(), null);
                return applied.outcome();
            });
        } catch (ApiException e) {
            if (OVER_QUOTA.contains(e.getCode().name())) {
                CaptureOutcome hold = CaptureOutcome.quotaHold(new CaptureOutcome.Quota(permitRefOf(in), decimal(in.data(), "volumeM3"),
                        detail(e, "availableM3")));
                eachOnItsOwn.executeWithoutResult(tx -> answer(entryId, hold, null, null));
                return hold;
            }
            eachOnItsOwn.executeWithoutResult(tx -> answer(entryId, null, null, e.getCode().name() + ": " + e.getMessage()));
            throw e;
        }
    }

    private Applied apply(CaptureEntryRequest in) {
        if (!in.data().isObject()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "data must be a JSON object", Map.of("field", "data"));
        }
        return switch (in.kind()) {
            case "TREE_SURVEY" -> treeSurvey(in);
            case "FELLING_LOG" -> fellingLog(in);
            case "LOG_TAG" -> logTag(in);
            default -> throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "kind must be TREE_SURVEY, FELLING_LOG or LOG_TAG");
        };
    }

    /** A new tree through FR-11, with its photo when one was taken. serverRef = the tree's tag. */
    private Applied treeSurvey(CaptureEntryRequest in) {
        JsonNode d = in.data();
        JsonNode gps = d.path("gps");
        TreeView tree = trees.create(new TreeInput(id(in.siteId(), "siteId"), text(d, "speciesCode"), decimal(d, "girthCm"),
                decimal(d, "heightM"), decimal(gps, "lat"), decimal(gps, "lng"), null,
                "Captured offline as " + in.recordId().trim(), null));
        Long treeId = Long.valueOf(tree.id());
        if (in.photo() != null && !in.photo().isBlank()) {
            trees.uploadPhoto(treeId, DataUrlFile.parse(in.photo(), tree.treeId()));
        }
        return new Applied(CaptureOutcome.synced(tree.treeId()), treeId);
    }

    /** A log cut from an approved tree; see the class comment. serverRef = the phone's log id. */
    private Applied fellingLog(CaptureEntryRequest in) {
        JsonNode d = in.data();
        String logNo = in.recordId().trim();
        Optional<LogRow> existing = logByNo(logNo);
        if (existing.isPresent()) {
            LogRow log = existing.get();
            Map<String, Object> values = new LinkedHashMap<>();
            values.put("lengthM", log.lengthM());
            values.put("midGirthCm", log.midGirthCm());
            values.put("treeId", log.treeTag());
            return new Applied(CaptureOutcome.conflict(new CaptureOutcome.Conflict(values, log.savedAt(), log.savedBy())), null);
        }

        String treeTag = text(d, "treeId");
        TreeRow tree = jdbc.query("SELECT id, lot_id, species_id, status FROM site.trees WHERE upper(tag_no) = upper(:tag)",
                Map.of("tag", treeTag), (rs, i) -> new TreeRow(rs.getLong("id"), rs.getLong("lot_id"),
                        rs.getObject("species_id", Long.class), rs.getString("status"))).stream().findFirst()
                .orElseThrow(() -> new ApiException(FieldCaptureErrorCode.UNKNOWN_TREE, "Tree " + treeTag
                        + " is not on the server yet. A tree surveyed offline must be synced and approved before it is felled",
                        Map.of("field", "treeId")));
        if ("PROTECTED".equals(tree.status())) {
            attempts.recordTree(tree.id(), ProtectedAttemptLog.Source.OFFLINE_CAPTURE);
            throw new ApiException(BusinessRuleCode.PROTECTED_SPECIES_BLOCKED, "Tree " + treeTag + " is a protected species and can't be felled");
        }
        if (!FELLABLE.contains(tree.status())) {
            throw new ApiException(FieldCaptureErrorCode.TREE_NOT_FELLABLE, "Tree " + treeTag + " is "
                    + tree.status().toLowerCase().replace('_', ' ') + ": only approved trees can be felled", Map.of("field", "treeId"));
        }
        BigDecimal volume = decimal(d, "volumeM3");
        if (volume.signum() <= 0) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "The log volume must be more than 0", Map.of("field", "volumeM3"));
        }

        Long felledTreeId = jdbc.query("SELECT id FROM felling.felled_trees WHERE tree_id = :tree AND status <> 'VOIDED'",
                Map.of("tree", tree.id()), (rs, i) -> rs.getLong("id")).stream().findFirst().orElse(null);
        WorkOrderRow order = felledTreeId != null
                ? jdbc.queryForObject("""
                        SELECT wo.id, wo.permit_id, wo.team_id FROM felling.felled_trees ft
                          JOIN felling.work_orders wo ON wo.id = ft.work_order_id WHERE ft.id = :id""",
                        Map.of("id", felledTreeId), (rs, i) -> workOrder(rs))
                : jdbc.query("""
                        SELECT id, permit_id, team_id FROM felling.work_orders
                         WHERE lot_id = :lot AND status IN ('PLANNED', 'IN_PROGRESS') ORDER BY planned_start DESC NULLS LAST, id DESC LIMIT 1""",
                        Map.of("lot", tree.lotId()), (rs, i) -> workOrder(rs)).stream().findFirst()
                        .orElseThrow(() -> new ApiException(FieldCaptureErrorCode.NO_OPEN_WORK_ORDER, "Tree " + treeTag
                                + "'s lot has no open felling work order"));
        if (order.permitId() == null) {
            throw new ApiException(FieldCaptureErrorCode.NO_PERMIT, "The work order of tree " + treeTag + " has no felling permit");
        }

        LocalDate felledOn = in.savedAt() == null ? CompanyClock.today()
                : min(in.savedAt().atZone(CompanyClock.ZONE).toLocalDate(), CompanyClock.today());
        String species = text(d, "speciesCode");
        // BR-01: the log's volume is recorded against the permit quota; over the quota this throws and nothing is saved.
        quota.record(new FellingEntryInput(String.valueOf(order.permitId()), felledOn, species, 1, volume, null));

        JsonNode gps = d.path("gps");
        if (felledTreeId == null) {
            felledTreeId = felledTrees.create(new FelledTreeRequest(order.id(), tree.id(), tree.speciesId(), felledOn, null, null,
                    gps.isObject() ? decimalOrNull(gps, "lat") : null, gps.isObject() ? decimalOrNull(gps, "lng") : null, null, null)).id();
            jdbc.update("UPDATE felling.felled_trees SET lot_id = :lot, permit_id = :permit, team_id = :team WHERE id = :id",
                    new MapSqlParameterSource("lot", tree.lotId()).addValue("permit", order.permitId())
                            .addValue("team", order.teamId(), Types.BIGINT).addValue("id", felledTreeId));
            jdbc.update("""
                    UPDATE site.trees SET status = 'FELLED', version = version + 1, updated_at = now(), updated_by = :me
                     WHERE id = :id AND status = 'APPROVED'""",
                    new MapSqlParameterSource("id", tree.id()).addValue("me", CurrentUser.idOrNull(), Types.BIGINT));
        }
        Long speciesId = jdbc.query("SELECT id FROM admin.species WHERE upper(code) = upper(:code) OR lower(common_name) = lower(:code)",
                Map.of("code", species), (rs, i) -> rs.getLong("id")).stream().findFirst().orElse(tree.speciesId());
        Long logId = logs.create(new TimberLogRequest(felledTreeId, speciesId, decimalOrNull(d, "lengthM"), null, null,
                decimalOrNull(d, "midGirthCm"), volume, null, null, null)).id();
        jdbc.update("UPDATE felling.logs SET log_no = :no WHERE id = :id", Map.of("no", logNo, "id", logId));
        return new Applied(CaptureOutcome.synced(logNo), logId);
    }

    /** The QR tag of a log. A log that already has another tag is a CONFLICT. serverRef = the log id. */
    private Applied logTag(CaptureEntryRequest in) {
        String logNo = in.recordId().trim();
        String tag = text(in.data(), "tagCode");
        LogRow log = logByNo(logNo).orElseThrow(() -> new ApiException(FieldCaptureErrorCode.UNKNOWN_LOG, "Log " + logNo
                + " is not on the server yet. Sync its felling log first"));
        if (log.qrCode() != null && !log.qrCode().equals(tag)) {
            Map<String, Object> values = new LinkedHashMap<>();
            values.put("tagCode", log.qrCode());
            values.put("treeId", log.treeTag());
            return new Applied(CaptureOutcome.conflict(new CaptureOutcome.Conflict(values, log.savedAt(), log.savedBy())), null);
        }
        if (log.qrCode() == null) {
            setTag(log, tag);
        }
        return new Applied(CaptureOutcome.synced(logNo), log.id());
    }

    // ---- conflicts and quota holds ------------------------------------------------------------------------------

    /**
     * KEEP_DEVICE writes the phone's values over the server's log (only while the log is ACTIVE) and logs the change in the
     * audit trail (BR-09); KEEP_SERVER keeps the server's values. Either way the entry is then SYNCED.
     */
    @Transactional
    public CaptureOutcome resolve(String clientId, ResolveConflictRequest body) {
        Stored entry = mine(clientId);
        if (!CaptureOutcome.CONFLICT.equals(entry.status())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Only an entry in conflict can be resolved (this one is "
                    + entry.status() + ")");
        }
        String logNo = entry.payload().path("recordId").asText();
        CaptureOutcome done = CaptureOutcome.synced(logNo);
        Long resultId = null;
        if ("KEEP_DEVICE".equals(body.resolution())) {
            JsonNode data = body.data() != null && body.data().isObject() ? body.data() : entry.payload().path("data");
            LogRow log = logByNo(logNo).orElseThrow(() -> new ApiException(FieldCaptureErrorCode.UNKNOWN_LOG, "Log " + logNo
                    + " is no longer on the server"));
            if (!"ACTIVE".equals(log.status())) {
                throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Log " + logNo + " is " + log.status().toLowerCase()
                        + " and can no longer be changed here");
            }
            resultId = log.id();
            switch (entry.kind()) {
                case "FELLING_LOG" -> keepDeviceLog(log, data);
                case "LOG_TAG" -> setTag(log, text(data, "tagCode"));
                default -> throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Only logs and tags can be in conflict");
            }
        }
        answer(entry.id(), done, resultId, null);
        audit.record("RESOLVE_" + body.resolution(), TABLE, entry.id(), Map.of("status", CaptureOutcome.CONFLICT),
                Map.of("status", CaptureOutcome.SYNCED, "recordId", logNo));
        return done;
    }

    /** FR-56: tells the compliance officers about a log held on the permit quota (once; a second call changes nothing). */
    @Transactional
    public void notifyCompliance(String clientId) {
        Stored entry = mine(clientId);
        if (!CaptureOutcome.QUOTA_HOLD.equals(entry.status())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Only an entry held on the quota can be sent to compliance");
        }
        int changed = jdbc.update("UPDATE " + TABLE + " SET notified_at = now(), updated_at = now() WHERE id = :id AND notified_at IS NULL",
                Map.of("id", entry.id()));
        if (changed == 0) {
            return;
        }
        CaptureOutcome.Quota held = entry.outcome() == null ? null : entry.outcome().quota();
        String permit = held == null ? permitRef(entry.payload()) : held.permitRef();
        String message = held == null ? "A felling log was held on the permit quota."
                : "Log " + entry.payload().path("recordId").asText() + " (" + held.entryVolumeM3().stripTrailingZeros().toPlainString()
                        + " m³) is over the quota left on permit " + permit + " (" + held.quotaLeftM3().stripTrailingZeros().toPlainString()
                        + " m³). Amend the quota or reject the log.";
        notifications.notifyRoles("felling-blocked", "Felling log held on the permit quota", message, "/licence-permit/quota-tracking",
                TABLE, entry.id());
    }

    // ---- storage ------------------------------------------------------------------------------------------------

    private record Stored(Long id, Long userId, String kind, String status, JsonNode payload, CaptureOutcome outcome) {
    }

    private record Applied(CaptureOutcome outcome, Long resultId) {
    }

    private record TreeRow(Long id, Long lotId, Long speciesId, String status) {
    }

    private record WorkOrderRow(Long id, Long permitId, Long teamId) {
    }

    private record LogRow(Long id, String logNo, BigDecimal lengthM, BigDecimal midGirthCm, BigDecimal volumeM3, String qrCode,
            String status, String treeTag, Instant savedAt, String savedBy) {
    }

    private Optional<Stored> find(UUID uuid) {
        return jdbc.query("SELECT id, user_id, entity_type, status, payload::text AS payload, outcome::text AS outcome FROM " + TABLE
                + " WHERE client_uuid = :uuid", Map.of("uuid", uuid), (rs, i) -> new Stored(rs.getLong("id"), rs.getObject("user_id", Long.class),
                rs.getString("entity_type"), rs.getString("status"), readTree(rs.getString("payload")),
                rs.getString("outcome") == null ? null : readOutcome(rs.getString("outcome")))).stream().findFirst();
    }

    /** The caller's own entry, or 404 (another user's entry is never shown). */
    private Stored mine(String clientId) {
        Long me = CurrentUser.requireId();
        return find(clientUuid(clientId)).filter(s -> me.equals(s.userId()))
                .orElseThrow(() -> new NotFoundException(TABLE, clientId));
    }

    /** Stores the entry as PENDING before it is applied, so the same entry id can never be applied twice. */
    private Long claim(UUID uuid, CaptureEntryRequest in, Long me) {
        ObjectNode payload = json.valueToTree(in);
        payload.remove("photo");
        payload.put("hasPhoto", in.photo() != null && !in.photo().isBlank());
        return jdbc.queryForObject("""
                INSERT INTO felling.field_sync_entries (client_uuid, user_id, entity_type, payload, status, received_at, created_by, updated_by)
                VALUES (:uuid, :me, :kind, CAST(:payload AS jsonb), 'PENDING', now(), :me, :me) RETURNING id""",
                new MapSqlParameterSource("uuid", uuid).addValue("me", me).addValue("kind", in.kind()).addValue("payload", write(payload)),
                Long.class);
    }

    /** Stores the answer (outcome) or the error of an entry. */
    private void answer(Long entryId, CaptureOutcome outcome, Long resultId, String error) {
        jdbc.update("""
                UPDATE felling.field_sync_entries
                   SET status = :status, outcome = CAST(:outcome AS jsonb), result_id = :result, error = :error,
                       version = version + 1, updated_at = now(), updated_by = :me
                 WHERE id = :id""", new MapSqlParameterSource("status", outcome == null ? FAILED : outcome.result())
                .addValue("outcome", outcome == null ? null : write(outcome), Types.VARCHAR)
                .addValue("result", resultId, Types.BIGINT)
                .addValue("error", error == null ? null : error.length() <= ERROR_MAX ? error : error.substring(0, ERROR_MAX), Types.VARCHAR)
                .addValue("me", CurrentUser.idOrNull(), Types.BIGINT).addValue("id", entryId));
    }

    private Optional<LogRow> logByNo(String logNo) {
        return jdbc.query("""
                SELECT l.id, l.log_no, l.length_m, l.mid_girth_cm, l.volume_m3, l.qr_code, l.status, t.tag_no,
                       COALESCE(l.updated_at, l.created_at) AS saved_at, u.full_name
                  FROM felling.logs l
                  LEFT JOIN felling.felled_trees ft ON ft.id = l.felled_tree_id
                  LEFT JOIN site.trees t ON t.id = ft.tree_id
                  LEFT JOIN auth.users u ON u.id = COALESCE(l.updated_by, l.created_by)
                 WHERE upper(l.log_no) = upper(:no)""", Map.of("no", logNo), (rs, i) -> new LogRow(rs.getLong("id"), rs.getString("log_no"),
                rs.getBigDecimal("length_m"), rs.getBigDecimal("mid_girth_cm"), rs.getBigDecimal("volume_m3"), rs.getString("qr_code"),
                rs.getString("status"), rs.getString("tag_no"), rs.getTimestamp("saved_at").toInstant(), rs.getString("full_name")))
                .stream().findFirst();
    }

    private void setTag(LogRow log, String tag) {
        Optional<String> other = jdbc.query("SELECT log_no FROM felling.logs WHERE qr_code = :tag AND id <> :id",
                Map.of("tag", tag, "id", log.id()), (rs, i) -> rs.getString("log_no")).stream().findFirst();
        if (other.isPresent()) {
            throw new ApiException(PlatformErrorCode.DATA_CONFLICT, "Tag " + tag + " is already on log " + other.get(),
                    Map.of("field", "tagCode"));
        }
        jdbc.update("UPDATE felling.logs SET qr_code = :tag, version = version + 1, updated_at = now(), updated_by = :me WHERE id = :id",
                new MapSqlParameterSource("tag", tag).addValue("me", CurrentUser.idOrNull(), Types.BIGINT).addValue("id", log.id()));
        audit.record("TAG", "felling.logs", log.id(), log.qrCode() == null ? null : Map.of("qrCode", log.qrCode()), Map.of("qrCode", tag));
    }

    /** "Keep mine" for a log: the phone's measurements replace the server's, and the change is in the audit trail (BR-09). */
    private void keepDeviceLog(LogRow log, JsonNode data) {
        BigDecimal length = decimalOrNull(data, "lengthM");
        BigDecimal girth = decimalOrNull(data, "midGirthCm");
        BigDecimal volume = decimalOrNull(data, "volumeM3");
        jdbc.update("""
                UPDATE felling.logs SET length_m = COALESCE(:length, length_m), mid_girth_cm = COALESCE(:girth, mid_girth_cm),
                       volume_m3 = COALESCE(:volume, volume_m3), version = version + 1, updated_at = now(), updated_by = :me
                 WHERE id = :id""", new MapSqlParameterSource().addValue("length", length, Types.NUMERIC).addValue("girth", girth, Types.NUMERIC)
                .addValue("volume", volume, Types.NUMERIC).addValue("me", CurrentUser.idOrNull(), Types.BIGINT).addValue("id", log.id()));
        Map<String, Object> before = new LinkedHashMap<>();
        before.put("lengthM", log.lengthM());
        before.put("midGirthCm", log.midGirthCm());
        before.put("volumeM3", log.volumeM3());
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("lengthM", length);
        after.put("midGirthCm", girth);
        after.put("volumeM3", volume);
        audit.record("ADJUST", "felling.logs", log.id(), before, after);
    }

    // ---- small helpers ------------------------------------------------------------------------------------------

    /** The phone's entry id as a uuid; ids that are not uuids (older browsers) map to a stable name-based uuid. */
    static UUID clientUuid(String clientId) {
        try {
            return UUID.fromString(clientId.trim());
        } catch (IllegalArgumentException notAUuid) {
            return UUID.nameUUIDFromBytes(("fr19:" + clientId.trim()).getBytes(StandardCharsets.UTF_8));
        }
    }

    private static WorkOrderRow workOrder(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new WorkOrderRow(rs.getLong("id"), rs.getObject("permit_id", Long.class), rs.getObject("team_id", Long.class));
    }

    private String permitRefOf(CaptureEntryRequest in) {
        return in.permitRef();
    }

    private static String permitRef(JsonNode payload) {
        return payload.path("permitRef").asText(null);
    }

    private static BigDecimal detail(ApiException e, String key) {
        Object value = e.getDetails() == null ? null : e.getDetails().get(key);
        return value instanceof BigDecimal b ? b : value instanceof Number n ? new BigDecimal(n.toString()) : BigDecimal.ZERO;
    }

    private static LocalDate min(LocalDate a, LocalDate b) {
        return a.isBefore(b) ? a : b;
    }

    private static Long id(String value, String field) {
        try {
            return Long.valueOf(value == null ? "" : value.trim());
        } catch (NumberFormatException e) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, field + " must be the lot id from the reference data",
                    Map.of("field", field));
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (!value.isValueNode() || value.asText().isBlank()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, field + " is required", Map.of("field", field));
        }
        return value.asText().trim();
    }

    private static BigDecimal decimal(JsonNode node, String field) {
        BigDecimal value = decimalOrNull(node, field);
        if (value == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, field + " is required", Map.of("field", field));
        }
        return value;
    }

    private static BigDecimal decimalOrNull(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (value.isNumber()) {
            return value.decimalValue();
        }
        if (value.isTextual() && !value.asText().isBlank()) {
            try {
                return new BigDecimal(value.asText().trim());
            } catch (NumberFormatException e) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, field + " must be a number", Map.of("field", field));
            }
        }
        return null;
    }

    private JsonNode readTree(String text) {
        try {
            return json.readTree(text);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Stored FR-19 payload is not JSON", e);
        }
    }

    private CaptureOutcome readOutcome(String text) {
        try {
            return json.readValue(text, CaptureOutcome.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Stored FR-19 outcome is not JSON", e);
        }
    }

    private String write(Object value) {
        try {
            return json.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("FR-19 value can't be written as JSON", e);
        }
    }
}
