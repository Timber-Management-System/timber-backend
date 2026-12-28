package lk.timbertrack.site.fr12_tree_approval.service;

import java.math.BigDecimal;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lk.timbertrack.admin.fr57_master_data.service.ProtectedAttemptLog;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import lk.timbertrack.businessrules.br01_permit_quota.PermitQuotaRule;
import lk.timbertrack.businessrules.br02_protected_species.ProtectedSpeciesRule;
import lk.timbertrack.businessrules.br07_maker_checker.MakerCheckerRule;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.licence.fr05_felling_permit.service.FellingPermitService;
import lk.timbertrack.site.fr11_tree_survey.service.TreeSurveyService;
import lk.timbertrack.site.fr12_tree_approval.api.dto.ApprovalTreeView;
import lk.timbertrack.site.fr12_tree_approval.api.dto.ApproveTreeRequest;
import lk.timbertrack.site.fr12_tree_approval.api.dto.BulkApproveRequest;
import lk.timbertrack.site.fr12_tree_approval.api.dto.BulkApproveResult;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * FR-12 Tree approval (screen S-03.4). The queue reads the FR-11 survey with each tree's FR-10 lot, the lot's permit
 * and the FR-13 flags, so a decision here is what FR-15 / FR-16 see (only APPROVED trees can be felled).
 * Approving runs every check again on the server (BR-01, BR-02, BR-06, BR-07). Decisions are never deleted (BR-09):
 * a rejected tree, or an approved tree that is not felled yet, can be re-opened with a reason.
 */
@Service
public class TreeApprovalService {

    public static final String EVENTS = "site.tree_approval_events";
    /** BR-09: same minimum as the frontend (REASON_MIN). */
    public static final int REASON_MIN = 10;

    /** The permit a lot is worked under: its newest permit still in use, else its newest one (the FR-10 rule). */
    private static final String QUEUE = """
            SELECT * FROM (
              SELECT t.id, t.tag_no, sp.common_name AS species, t.lot_id,
                     COALESCE(s.name, s.site_code) || ' / ' || lo.lot_no AS lot_label, lo.lot_no, COALESCE(s.name, s.site_code) AS site_name,
                     t.latitude, t.longitude, t.girth_cm, t.height_m, t.est_volume_m3, t.photo_name, t.notes,
                     u.full_name AS surveyed_by_name, COALESCE(t.surveyed_by, t.created_by) AS maker_id, t.created_at, t.status, t.version,
                     (t.is_protected OR t.status = 'PROTECTED' OR EXISTS (SELECT 1 FROM site.protected_species ps
                        WHERE ps.species_id = t.species_id AND ps.status = 'PROTECTED')) AS is_protected,
                     EXISTS (SELECT 1 FROM site.protected_species ps WHERE ps.species_id = t.species_id AND ps.status = 'RESTRICTED') AS is_restricted,
                     pm.id AS permit_id, pm.permit_no, pm.status AS permit_status, pm.expires_on, pm.total_quota_m3, pm.quota_trees,
                     COALESCE(pu.used_m3, 0) AS used_m3, COALESCE(pc.committed_m3, 0) AS committed_m3, COALESCE(pc.counted_trees, 0) AS counted_trees,
                     ARRAY(SELECT s2.common_name FROM licence.permit_species_quotas q JOIN admin.species s2 ON s2.id = q.species_id
                            WHERE q.permit_id = pm.id ORDER BY s2.common_name) AS permit_species
                FROM site.trees t
                JOIN site.lots lo ON lo.id = t.lot_id
                JOIN site.sites s ON s.id = lo.site_id
                LEFT JOIN admin.species sp ON sp.id = t.species_id
                LEFT JOIN auth.users u ON u.id = t.surveyed_by
                LEFT JOIN LATERAL (
                      SELECT p.id, p.permit_no, p.status, p.expires_on, p.total_quota_m3, p.quota_trees
                        FROM licence.permit_lots pl JOIN licence.felling_permits p ON p.id = pl.permit_id
                       WHERE pl.lot_id = t.lot_id AND p.status <> 'REJECTED'
                       ORDER BY (p.status IN ('ACTIVE', 'SUSPENDED', 'PENDING', 'DRAFT')) DESC, p.valid_from DESC NULLS LAST, p.id DESC
                       LIMIT 1) pm ON true
                LEFT JOIN LATERAL (
                      SELECT sum(e.volume_m3) AS used_m3 FROM licence.felling_entries e
                       WHERE e.permit_id = pm.id AND e.status = 'APPROVED') pu ON true
                LEFT JOIN LATERAL (
                      SELECT sum(t2.est_volume_m3) FILTER (WHERE t2.status = 'APPROVED') AS committed_m3, count(*) AS counted_trees
                        FROM site.trees t2
                       WHERE t2.id <> t.id AND t2.status IN ('APPROVED', 'FELLED')
                         AND t2.lot_id IN (SELECT pl2.lot_id FROM licence.permit_lots pl2 WHERE pl2.permit_id = pm.id)) pc ON true
            ) v
            """;
    private static final String ORDER = """
             ORDER BY CASE v.status WHEN 'PENDING_APPROVAL' THEN 0 WHEN 'PROTECTED' THEN 1 WHEN 'APPROVED' THEN 2
                      WHEN 'REJECTED' THEN 3 ELSE 4 END, v.created_at DESC, v.id DESC""";

    private record Row(Long id, String tag, String species, Long lotId, String lot, BigDecimal latitude, BigDecimal longitude,
            BigDecimal girth, BigDecimal height, BigDecimal volume, String photo, String notes, String surveyedBy, Long makerId,
            Instant surveyedAt, String status, long version, boolean isProtected, boolean isRestricted, Long permitId, String permitNo,
            String permitStatus, LocalDate permitUntil, BigDecimal quotaM3, Integer quotaTrees, BigDecimal usedM3, BigDecimal committedM3,
            int countedTrees, List<String> permitSpecies) {
    }

    private final NamedParameterJdbcTemplate jdbc;
    private final TreeSurveyService trees;
    private final FellingPermitService permits;
    private final TransactionTemplate eachOnItsOwn;
    private final ProtectedAttemptLog attempts;

    public TreeApprovalService(NamedParameterJdbcTemplate jdbc, TreeSurveyService trees, FellingPermitService permits,
            PlatformTransactionManager transactions, ProtectedAttemptLog attempts) {
        this.attempts = attempts;
        this.jdbc = jdbc;
        this.trees = trees;
        this.permits = permits;
        this.eachOnItsOwn = new TransactionTemplate(transactions);
        this.eachOnItsOwn.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    // ---- reading ------------------------------------------------------------------------------------------------

    /** The queue, pending first, then newest survey first. Filters: q (tag, species, site, lot, permit), status, siteLotId. */
    @Transactional(readOnly = true)
    public PageResponse<ApprovalTreeView> list(PageQuery page, String status, Long siteLotId) {
        MapSqlParameterSource p = new MapSqlParameterSource();
        List<String> where = new ArrayList<>();
        if (page.q() != null && !page.q().isBlank()) {
            where.add("(v.tag_no ILIKE :q OR v.species ILIKE :q OR v.site_name ILIKE :q OR v.lot_no ILIKE :q OR v.permit_no ILIKE :q)");
            p.addValue("q", "%" + page.q().trim() + "%");
        }
        if (status != null && !status.isBlank()) {
            String s = status.trim().toUpperCase(Locale.ROOT);
            s = "PENDING".equals(s) ? "PENDING_APPROVAL" : s;
            if (!TreeSurveyService.STATUSES.contains(s)) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Unknown status " + status);
            }
            where.add("v.status = :status");
            p.addValue("status", s);
        }
        if (siteLotId != null) {
            where.add("v.lot_id = :lot");
            p.addValue("lot", siteLotId);
        }
        String filter = where.isEmpty() ? "" : " WHERE " + String.join(" AND ", where);
        Long total = jdbc.queryForObject("SELECT count(*) FROM (" + QUEUE + filter + ") c", p, Long.class);
        p.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<Row> rows = jdbc.query(QUEUE + filter + " " + ORDER + " LIMIT :limit OFFSET :offset", p, (rs, i) -> row(rs));
        Map<Long, List<ApprovalTreeView.Event>> history = history(rows.stream().map(Row::id).toList());
        return new PageResponse<>(rows.stream().map(r -> view(r, history.getOrDefault(r.id(), List.of()))).toList(),
                page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    @Transactional(readOnly = true)
    public ApprovalTreeView get(Long treeId) {
        Row r = find(treeId).orElseThrow(() -> notFound(treeId));
        return view(r, history(List.of(treeId)).getOrDefault(treeId, List.of()));
    }

    // ---- decisions ----------------------------------------------------------------------------------------------

    /** PENDING to APPROVED when every check passes. The surveyor can't approve their own tree (BR-07). */
    @Transactional
    public ApprovalTreeView approve(Long treeId, ApproveTreeRequest in) {
        lockTree(treeId);
        Row r = find(treeId).orElseThrow(() -> notFound(treeId));
        if (!"PENDING_APPROVAL".equals(r.status())) {
            throw new ApiException(TreeApprovalErrorCode.NOT_PENDING, "Tree " + r.tag() + " is " + r.status() + ", not waiting for approval");
        }
        Long me = CurrentUser.requireId();
        MakerCheckerRule.check(r.makerId(), me);
        if (r.permitId() != null) {
            // Approvals on one permit are checked one at a time, so two approvers can't both use the last of the quota.
            jdbc.query("SELECT id FROM licence.felling_permits WHERE id = :id FOR NO KEY UPDATE", new MapSqlParameterSource("id", r.permitId()),
                    (rs, i) -> rs.getLong(1));
            r = find(treeId).orElseThrow();
        }
        String approvalRef = in == null ? null : blankToNull(in.approvalRef());
        List<String> failed = failedChecks(r, approvalRef);
        if (!failed.isEmpty()) {
            if (failed.contains("notProtected")) {
                attempts.recordTree(treeId, ProtectedAttemptLog.Source.TREE_APPROVAL);
            }
            throw new ApiException(TreeApprovalErrorCode.APPROVAL_CHECKS_FAILED,
                    "Tree " + r.tag() + " can't be approved: " + String.join(", ", failed), Map.of("failed", failed));
        }
        String note = in == null ? null : blankToNull(in.note());
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("permit", r.permitNo());
        if (note != null) {
            details.put("note", note);
        }
        if (approvalRef != null) {
            details.put("approvalRef", approvalRef);
        }
        trees.changeStatus(treeId, Set.of("PENDING_APPROVAL"), "APPROVED", "APPROVE", details);
        event(treeId, "APPROVED", note, approvalRef, me);
        return get(treeId);
    }

    @Transactional
    public ApprovalTreeView reject(Long treeId, String reason) {
        String why = requireReason(reason);
        lockTree(treeId);
        Row r = find(treeId).orElseThrow(() -> notFound(treeId));
        if (!"PENDING_APPROVAL".equals(r.status())) {
            throw new ApiException(TreeApprovalErrorCode.NOT_PENDING, "Tree " + r.tag() + " is " + r.status() + ", not waiting for approval");
        }
        trees.changeStatus(treeId, Set.of("PENDING_APPROVAL"), "REJECTED", "REJECT", Map.of("reason", why));
        event(treeId, "REJECTED", why, null, CurrentUser.requireId());
        return get(treeId);
    }

    /** Back to the queue: a rejected tree, or an approved tree that has not been felled. */
    @Transactional
    public ApprovalTreeView reopen(Long treeId, String reason) {
        String why = requireReason(reason);
        lockTree(treeId);
        Row r = find(treeId).orElseThrow(() -> notFound(treeId));
        if (!"APPROVED".equals(r.status()) && !"REJECTED".equals(r.status())) {
            throw new ApiException(TreeApprovalErrorCode.NOT_DECIDED, "Tree " + r.tag() + " is " + r.status() + " and can't be re-opened");
        }
        trees.changeStatus(treeId, Set.of("APPROVED", "REJECTED"), "PENDING_APPROVAL", "REOPEN", Map.of("reason", why));
        event(treeId, "REOPENED", why, null, CurrentUser.requireId());
        return get(treeId);
    }

    /** Each tree is approved in its own transaction: one failure does not undo or stop the others. */
    public BulkApproveResult bulkApprove(BulkApproveRequest in) {
        List<BulkApproveResult.Outcome> results = new ArrayList<>();
        int ok = 0;
        for (Long id : in.treeIds().stream().distinct().toList()) {
            try {
                eachOnItsOwn.executeWithoutResult(status -> approve(id, new ApproveTreeRequest(in.note(), null)));
                results.add(new BulkApproveResult.Outcome(String.valueOf(id), true, null, null, List.of()));
                ok++;
            } catch (ApiException e) { // business rule violations are ApiExceptions too
                @SuppressWarnings("unchecked")
                List<String> failed = e.getDetails() != null && e.getDetails().get("failed") instanceof List<?> list
                        ? (List<String>) list : List.of();
                results.add(new BulkApproveResult.Outcome(String.valueOf(id), false, e.getCode().name(), e.getMessage(), failed));
            }
        }
        return new BulkApproveResult(ok, results.size() - ok, results);
    }

    // ---- checks -------------------------------------------------------------------------------------------------

    /** The same checks as the review dialog (frontend schemas/approval-checks.ts), in the same order. */
    private List<String> failedChecks(Row r, String approvalRef) {
        List<String> failed = new ArrayList<>();
        try {
            ProtectedSpeciesRule.check(r.isProtected(), approvalRef);
        } catch (BusinessRuleViolation e) {
            failed.add("notProtected");
        }
        boolean permitOk = r.permitId() != null;
        if (permitOk) {
            try {
                permits.requireActiveOn(r.permitId(), CompanyClock.today());
            } catch (BusinessRuleViolation e) {
                permitOk = false;
            }
        }
        if (!permitOk) {
            failed.add("validPermit");
        }
        if (r.permitId() == null || r.species() == null || r.permitSpecies().stream().noneMatch(s -> s.equalsIgnoreCase(r.species()))) {
            failed.add("speciesOnPermit");
        }
        boolean quotaOk = r.permitId() != null && r.volume() != null;
        if (quotaOk) {
            try {
                PermitQuotaRule.check(r.quotaTrees(), r.countedTrees(), r.quotaM3(), r.usedM3().add(r.committedM3()), 1, r.volume());
            } catch (BusinessRuleViolation e) {
                quotaOk = false;
            }
        }
        if (!quotaOk) {
            failed.add("quotaEnough");
        }
        if (!positive(r.girth()) || !positive(r.height()) || !positive(r.volume())) {
            failed.add("surveyComplete");
        }
        if (r.photo() == null || r.photo().isBlank() || !validGps(r.latitude(), r.longitude())) {
            failed.add("photoGps");
        }
        return failed;
    }

    private static boolean positive(BigDecimal value) {
        return value != null && value.signum() > 0;
    }

    private static boolean validGps(BigDecimal lat, BigDecimal lng) {
        return lat != null && lng != null && lat.abs().compareTo(BigDecimal.valueOf(90)) <= 0 && lng.abs().compareTo(BigDecimal.valueOf(180)) <= 0
                && !(lat.signum() == 0 && lng.signum() == 0);
    }

    // ---- helpers ------------------------------------------------------------------------------------------------

    private Optional<Row> find(Long treeId) {
        return jdbc.query(QUEUE + " WHERE v.id = :id", new MapSqlParameterSource("id", treeId), (rs, i) -> row(rs)).stream().findFirst();
    }

    private void lockTree(Long treeId) {
        if (jdbc.query("SELECT id FROM site.trees WHERE id = :id FOR UPDATE", new MapSqlParameterSource("id", treeId), (rs, i) -> rs.getLong(1))
                .isEmpty()) {
            throw notFound(treeId);
        }
    }

    private void event(Long treeId, String action, String note, String approvalRef, Long by) {
        jdbc.update("""
                INSERT INTO site.tree_approval_events (tree_id, action, reason, approval_ref, by_user, at, created_by, updated_by)
                VALUES (:tree, :action, :note, :ref, :by, now(), :by, :by)""",
                new MapSqlParameterSource("tree", treeId).addValue("action", action).addValue("note", note).addValue("ref", approvalRef)
                        .addValue("by", by));
    }

    private Map<Long, List<ApprovalTreeView.Event>> history(List<Long> treeIds) {
        Map<Long, List<ApprovalTreeView.Event>> out = new LinkedHashMap<>();
        if (treeIds.isEmpty()) {
            return out;
        }
        jdbc.query("""
                SELECT e.tree_id, e.action, u.full_name, e.at, e.reason FROM site.tree_approval_events e
                  LEFT JOIN auth.users u ON u.id = e.by_user
                 WHERE e.tree_id IN (:ids) ORDER BY e.at, e.id""", new MapSqlParameterSource("ids", treeIds), rs -> {
            Timestamp at = rs.getTimestamp("at");
            out.computeIfAbsent(rs.getLong("tree_id"), k -> new ArrayList<>()).add(new ApprovalTreeView.Event(rs.getString("action"),
                    rs.getString("full_name"), at == null ? null : at.toInstant(), rs.getString("reason") == null ? "" : rs.getString("reason")));
        });
        return out;
    }

    private static String requireReason(String reason) {
        String why = reason == null ? "" : reason.trim();
        if (why.length() < REASON_MIN) {
            throw new ApiException(TreeApprovalErrorCode.REASON_REQUIRED, "Give a reason of at least " + REASON_MIN + " characters");
        }
        return why;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static ApiException notFound(Long id) {
        return new ApiException(PlatformErrorCode.NOT_FOUND, "Tree " + id + " was not found");
    }

    private static BigDecimal plain(BigDecimal value) {
        if (value == null) {
            return null;
        }
        BigDecimal stripped = value.stripTrailingZeros();
        return stripped.scale() < 0 ? stripped.setScale(0) : stripped;
    }

    private static Row row(ResultSet rs) throws SQLException {
        Timestamp created = rs.getTimestamp("created_at");
        Array species = rs.getArray("permit_species");
        List<String> permitSpecies = species == null ? List.of() : Arrays.asList((String[]) species.getArray());
        return new Row(rs.getLong("id"), rs.getString("tag_no"), rs.getString("species"), rs.getLong("lot_id"), rs.getString("lot_label"),
                rs.getBigDecimal("latitude"), rs.getBigDecimal("longitude"), rs.getBigDecimal("girth_cm"), rs.getBigDecimal("height_m"),
                rs.getBigDecimal("est_volume_m3"), rs.getString("photo_name"), rs.getString("notes"), rs.getString("surveyed_by_name"),
                rs.getObject("maker_id", Long.class), created == null ? null : created.toInstant(), rs.getString("status"), rs.getLong("version"),
                rs.getBoolean("is_protected"), rs.getBoolean("is_restricted"), rs.getObject("permit_id", Long.class), rs.getString("permit_no"),
                rs.getString("permit_status"), rs.getObject("expires_on", LocalDate.class), rs.getBigDecimal("total_quota_m3"),
                rs.getObject("quota_trees", Integer.class), rs.getBigDecimal("used_m3"), rs.getBigDecimal("committed_m3"),
                rs.getInt("counted_trees"), permitSpecies);
    }

    private static ApprovalTreeView view(Row r, List<ApprovalTreeView.Event> history) {
        ApprovalTreeView.PermitSnapshot permit = r.permitId() == null ? null
                : new ApprovalTreeView.PermitSnapshot(r.permitNo(), r.permitStatus(), r.permitUntil(), r.permitSpecies(),
                        plain(r.quotaM3() == null ? BigDecimal.ZERO : r.quotaM3()), plain(r.usedM3()));
        BigDecimal left = r.permitId() == null || r.quotaM3() == null ? BigDecimal.ZERO
                : r.quotaM3().subtract(r.usedM3()).subtract(r.committedM3()).max(BigDecimal.ZERO);
        String status = "PENDING_APPROVAL".equals(r.status()) ? "PENDING" : r.status();
        return new ApprovalTreeView(String.valueOf(r.id()), r.tag(), r.species(), String.valueOf(r.lotId()), r.lot(), plain(r.latitude()),
                plain(r.longitude()), plain(r.girth()), plain(r.height()), plain(r.volume()), r.photo() == null ? "" : r.photo(),
                r.notes() == null ? "" : r.notes(), r.surveyedBy() == null ? "" : r.surveyedBy(), r.surveyedAt(), status,
                r.permitNo() == null ? "" : r.permitNo(), permit, plain(r.committedM3()), plain(left), r.isProtected(), r.isRestricted(),
                history, r.version());
    }
}
