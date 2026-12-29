package lk.timbertrack.admin.fr57_master_data.service;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import lk.timbertrack.admin.fr57_master_data.api.dto.TaxRateInput;
import lk.timbertrack.admin.fr57_master_data.api.dto.TaxRateView;
import lk.timbertrack.businessrules.br07_maker_checker.MakerCheckerRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-57 tax rates: dated, approved by a second person (BR-07), never edited or deleted (BR-09). */
@Service
public class TaxRateService {

    private static final String TABLE = "admin.tax_rates";

    private static final String SELECT = """
            SELECT t.id, t.code, t.name, t.tax_type, t.rate_pct, t.applies_to, t.effective_from, t.effective_to, t.status,
                   t.created_by, c.full_name AS created_name, d.full_name AS decided_name, t.decided_at, t.decision_note
              FROM admin.tax_rates t
              LEFT JOIN auth.users c ON c.id = t.created_by
              LEFT JOIN auth.users d ON d.id = t.decided_by
            """;

    private record Pending(String taxType, String appliesTo, LocalDate from, String status, Long createdBy) {
    }

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;

    public TaxRateService(NamedParameterJdbcTemplate jdbc, AuditService audit) {
        this.jdbc = jdbc;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<TaxRateView> list() {
        return jdbc.query(SELECT + " ORDER BY (t.status = 'PENDING') DESC, t.effective_from DESC, t.id DESC",
                new MapSqlParameterSource(), (rs, n) -> view(rs));
    }

    /** The approved VAT rate for local sales in force on a day; empty when none was in force then. */
    @Transactional(readOnly = true)
    public Optional<BigDecimal> vatRateOn(LocalDate day) {
        return jdbc.query("""
                SELECT rate_pct FROM admin.tax_rates
                 WHERE status = 'APPROVED' AND tax_type = 'VAT' AND applies_to = 'LOCAL_SALES'
                   AND effective_from <= :day AND (effective_to IS NULL OR effective_to >= :day)
                 ORDER BY effective_from DESC
                 LIMIT 1
                """, new MapSqlParameterSource("day", day), (rs, n) -> rs.getBigDecimal("rate_pct")).stream().findFirst();
    }

    @Transactional
    public TaxRateView create(TaxRateInput in) {
        String code = in.code().trim().toUpperCase(Locale.ROOT);
        Long same = jdbc.queryForObject("SELECT count(*) FROM admin.tax_rates WHERE lower(code) = lower(:code) AND status <> 'REJECTED'",
                new MapSqlParameterSource("code", code), Long.class);
        if (same != null && same > 0) {
            throw new ApiException(MasterDataErrorCode.DUPLICATE_CODE, "A tax rate with the code " + code + " already exists");
        }
        requireLaterThanApproved(in.taxType(), in.appliesTo(), in.effectiveFrom());
        Long me = CurrentUser.requireId();
        Long id = jdbc.queryForObject("""
                INSERT INTO admin.tax_rates (code, name, tax_type, rate_pct, applies_to, effective_from, created_by, updated_by)
                VALUES (:code, :name, :type, :rate, :applies, :from, :me, :me)
                RETURNING id
                """, new MapSqlParameterSource("code", code).addValue("name", in.name().trim()).addValue("type", in.taxType())
                .addValue("rate", in.ratePct()).addValue("applies", in.appliesTo()).addValue("from", in.effectiveFrom())
                .addValue("me", me), Long.class);
        TaxRateView created = get(id);
        audit.record("CREATE", TABLE, id, null, created);
        return created;
    }

    /** Puts a rate into force from its date; the rate it replaces ends the day before. */
    @Transactional
    public TaxRateView approve(long id) {
        Pending rate = pending(id);
        Long me = CurrentUser.requireId();
        MakerCheckerRule.check(rate.createdBy(), me);
        requireLaterThanApproved(rate.taxType(), rate.appliesTo(), rate.from());
        MapSqlParameterSource p = new MapSqlParameterSource("id", id).addValue("type", rate.taxType())
                .addValue("applies", rate.appliesTo()).addValue("from", rate.from()).addValue("until", rate.from().minusDays(1))
                .addValue("me", me);
        jdbc.update("""
                UPDATE admin.tax_rates SET effective_to = :until, updated_at = now(), updated_by = :me, version = version + 1
                 WHERE status = 'APPROVED' AND tax_type = :type AND applies_to = :applies
                   AND (effective_to IS NULL OR effective_to >= :from)
                """, p);
        jdbc.update("""
                UPDATE admin.tax_rates SET status = 'APPROVED', decided_by = :me, decided_at = now(), updated_at = now(),
                       updated_by = :me, version = version + 1
                 WHERE id = :id
                """, p);
        audit.record("APPROVE", TABLE, id, Map.of("status", "PENDING"), Map.of("status", "APPROVED"));
        return get(id);
    }

    /** Refuses a waiting rate; its creator may also use this to withdraw it. */
    @Transactional
    public TaxRateView reject(long id, String reason) {
        pending(id);
        Long me = CurrentUser.requireId();
        jdbc.update("""
                UPDATE admin.tax_rates SET status = 'REJECTED', decided_by = :me, decided_at = now(), decision_note = :note,
                       updated_at = now(), updated_by = :me, version = version + 1
                 WHERE id = :id
                """, new MapSqlParameterSource("id", id).addValue("me", me).addValue("note", reason.trim()));
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("status", "REJECTED");
        after.put("reason", reason.trim());
        audit.record("REJECT", TABLE, id, Map.of("status", "PENDING"), after);
        return get(id);
    }

    private Pending pending(long id) {
        Pending rate = jdbc.query("""
                SELECT tax_type, applies_to, effective_from, status, created_by FROM admin.tax_rates WHERE id = :id FOR UPDATE
                """, new MapSqlParameterSource("id", id), (rs, n) -> new Pending(rs.getString("tax_type"), rs.getString("applies_to"),
                rs.getDate("effective_from").toLocalDate(), rs.getString("status"), rs.getObject("created_by", Long.class)))
                .stream().findFirst().orElseThrow(() -> new NotFoundException(TABLE, id));
        if (!"PENDING".equals(rate.status())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "This rate has already been decided");
        }
        return rate;
    }

    /** Past rates are kept as they were: a new rate must start after every approved rate of the same tax. */
    private void requireLaterThanApproved(String taxType, String appliesTo, LocalDate from) {
        LocalDate latest = jdbc.queryForObject("""
                SELECT max(effective_from) FROM admin.tax_rates
                 WHERE status = 'APPROVED' AND tax_type = :type AND applies_to = :applies
                """, new MapSqlParameterSource("type", taxType).addValue("applies", appliesTo), LocalDate.class);
        if (latest != null && !from.isAfter(latest)) {
            throw new ApiException(MasterDataErrorCode.TAX_RATE_DATE,
                    "The new rate must start after " + latest + ", when the current one started");
        }
    }

    private TaxRateView get(long id) {
        return jdbc.query(SELECT + " WHERE t.id = :id", new MapSqlParameterSource("id", id), (rs, n) -> view(rs)).get(0);
    }

    private static TaxRateView view(ResultSet rs) throws SQLException {
        LocalDate from = rs.getDate("effective_from").toLocalDate();
        LocalDate to = rs.getDate("effective_to") == null ? null : rs.getDate("effective_to").toLocalDate();
        String status = rs.getString("status");
        if ("APPROVED".equals(status)) {
            LocalDate today = CompanyClock.today();
            status = from.isAfter(today) ? "SCHEDULED" : to != null && to.isBefore(today) ? "EXPIRED" : "ACTIVE";
        }
        Long creator = rs.getObject("created_by", Long.class);
        Timestamp decided = rs.getTimestamp("decided_at");
        return new TaxRateView(rs.getLong("id"), rs.getString("code"), rs.getString("name"), rs.getString("tax_type"),
                rs.getBigDecimal("rate_pct"), rs.getString("applies_to"), from, to, status,
                creator != null && Objects.equals(creator, CurrentUser.requireId()), rs.getString("created_name"),
                rs.getString("decided_name"), decided == null ? null : decided.toInstant(), rs.getString("decision_note"));
    }
}
