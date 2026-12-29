package lk.timbertrack.admin.fr57_master_data.service;

import java.sql.Timestamp;
import java.util.List;
import lk.timbertrack.admin.fr57_master_data.api.dto.ProtectedRegisterRow;
import lk.timbertrack.core.time.CompanyClock;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** S-22.3: the FR-13 list together with species flagged in master data, and what BR-02 has refused. */
@Service
public class ProtectedRegisterService {

    private static final String REGISTER = """
            SELECT ps.id AS entry_id, sp.code, sp.common_name, COALESCE(ps.scientific_name, sp.scientific_name) AS scientific,
                   COALESCE(NULLIF(sp.local_name, ''), sp.name_si) AS local_name, ps.authority,
                   COALESCE(ps.legal_ref, sp.legal_reference) AS legal_ref, COALESCE(ps.status, 'PROTECTED') AS status,
                   since.at AS since_at, u.full_name AS approved_by,
                   (SELECT count(*) FROM site.protected_attempts a WHERE a.species_id = sp.id) AS attempts
              FROM admin.species sp
              LEFT JOIN site.protected_species ps ON ps.species_id = sp.id
              LEFT JOIN LATERAL (
                    SELECT e.at, e.by_user FROM site.protected_species_events e
                     WHERE e.protected_species_id = ps.id AND e.event IN ('ADDED', 'UPDATED') AND e.to_status = ps.status
                     ORDER BY e.at DESC, e.id DESC LIMIT 1) since ON true
              LEFT JOIN auth.users u ON u.id = since.by_user
             WHERE ps.id IS NOT NULL OR sp.is_protected
             ORDER BY CASE COALESCE(ps.status, 'PROTECTED') WHEN 'PROTECTED' THEN 0 WHEN 'RESTRICTED' THEN 1 ELSE 2 END,
                      lower(sp.common_name), sp.id
            """;

    private final JdbcTemplate jdbc;

    public ProtectedRegisterService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<ProtectedRegisterRow> list() {
        return jdbc.query(REGISTER, (rs, i) -> {
            Timestamp since = rs.getTimestamp("since_at");
            return new ProtectedRegisterRow(rs.getObject("entry_id", Long.class), rs.getString("code"), rs.getString("common_name"),
                    rs.getString("scientific"), rs.getString("local_name"), rs.getString("authority"), rs.getString("legal_ref"),
                    rs.getString("status"), since == null ? null : since.toInstant().atZone(CompanyClock.ZONE).toLocalDate(),
                    rs.getString("approved_by"), rs.getLong("attempts"));
        });
    }
}
