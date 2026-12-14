package lk.timbertrack.core.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.TraceIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Writes one row to admin.audit_log (FR-03). The table is append-only (trigger), so rows can never be changed.
 * Runs in the caller's transaction: if the change rolls back, so does its audit row.
 */
@Service
public class AuditService {

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    public AuditService(JdbcTemplate jdbc, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    public void record(String action, String entityType, Long entityId, Object oldValue, Object newValue) {
        Long userId = CurrentUser.idOrNull();
        jdbc.update("""
                INSERT INTO admin.audit_log (at, user_id, ip, action, entity_type, entity_id, old_value, new_value, trace_id, created_by)
                VALUES (now(), ?, CAST(? AS inet), ?, ?, ?, CAST(? AS jsonb), CAST(? AS jsonb), ?, ?)
                """, userId, clientIp(), action, entityType, entityId, json(oldValue), json(newValue), MDC.get(TraceIdFilter.MDC_KEY), userId);
    }

    private String json(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Cannot write audit value as JSON", ex);
        }
    }

    private static String clientIp() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest request = attrs.getRequest();
            return request.getRemoteAddr();
        }
        return null;
    }
}
