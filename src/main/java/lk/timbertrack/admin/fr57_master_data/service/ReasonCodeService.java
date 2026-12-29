package lk.timbertrack.admin.fr57_master_data.service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import lk.timbertrack.admin.fr57_master_data.api.dto.ReasonCodeInput;
import lk.timbertrack.admin.fr57_master_data.api.dto.ReasonCodeView;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-57 reason code lists (S-22.6). */
@Service
public class ReasonCodeService {

    private static final String TABLE = "admin.reason_codes";

    /** Stock adjustments (FR-31) and downtime (FR-27) keep the code or the wording; the other lists keep neither. */
    private static final String REASONS = """
            SELECT r.*,
                   CASE r.list_name
                     WHEN 'STOCK_ADJUSTMENT' THEN (SELECT count(*) FROM inventory.stock_adjustments a
                                                    WHERE lower(a.reason_code) IN (lower(r.code), lower(r.reason))
                                                      AND a.created_at >= date_trunc('year', now()))
                     WHEN 'MACHINE_DOWNTIME' THEN (SELECT count(*) FROM sawmill.machine_downtime d
                                                    WHERE lower(d.reason_code) IN (lower(r.code), lower(r.reason))
                                                      AND d.started_at >= date_trunc('year', now()))
                   END AS used
              FROM admin.reason_codes r
            """;

    private final JdbcTemplate jdbc;
    private final AuditService audit;

    public ReasonCodeService(JdbcTemplate jdbc, AuditService audit) {
        this.jdbc = jdbc;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<ReasonCodeView> list() {
        return jdbc.query(REASONS + " ORDER BY r.list_name, r.id", (rs, i) -> reason(rs));
    }

    @Transactional
    public ReasonCodeView create(ReasonCodeInput in) {
        String code = in.code().trim();
        Integer same = jdbc.queryForObject("SELECT count(*) FROM admin.reason_codes WHERE lower(code) = lower(?)", Integer.class, code);
        if (same != null && same > 0) {
            throw new ApiException(MasterDataErrorCode.DUPLICATE_CODE, "Reason code " + code + " is already used (codes are never reused)");
        }
        Long me = CurrentUser.requireId();
        Long id = jdbc.queryForObject("""
                INSERT INTO admin.reason_codes (list_name, code, reason, needs_approval, needs_photo, created_by, updated_by)
                VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, in.list(), code, in.reason().trim(), in.needsApproval(), in.needsPhoto(), me, me);
        ReasonCodeView created = get(id);
        audit.record("CREATE", TABLE, id, null, created);
        return created;
    }

    @Transactional
    public ReasonCodeView update(long id, ReasonCodeInput in) {
        ReasonCodeView before = get(id);
        if (!before.code().equalsIgnoreCase(in.code().trim()) || !before.list().equals(in.list())) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "A reason's code and list cannot change");
        }
        if (in.version() != null && in.version() != before.version()) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT, "This reason was changed by someone else. Reload it and try again.");
        }
        jdbc.update("""
                UPDATE admin.reason_codes SET reason = ?, needs_approval = ?, needs_photo = ?, active = ?, version = version + 1,
                       updated_at = now(), updated_by = ? WHERE id = ?
                """, in.reason().trim(), in.needsApproval(), in.needsPhoto(), in.active() == null ? before.active() : in.active(),
                CurrentUser.requireId(), id);
        ReasonCodeView after = get(id);
        audit.record("UPDATE", TABLE, id, before, after);
        return after;
    }

    private ReasonCodeView get(long id) {
        return jdbc.query(REASONS + " WHERE r.id = ?", (rs, i) -> reason(rs), id).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("Reason code", id));
    }

    private static ReasonCodeView reason(ResultSet rs) throws SQLException {
        int used = rs.getInt("used");
        Integer usedThisYear = rs.wasNull() ? null : used;
        return new ReasonCodeView(rs.getLong("id"), rs.getString("list_name"), rs.getString("code"), rs.getString("reason"),
                rs.getBoolean("needs_approval"), rs.getBoolean("needs_photo"), usedThisYear, rs.getBoolean("active"),
                rs.getLong("version"));
    }
}
