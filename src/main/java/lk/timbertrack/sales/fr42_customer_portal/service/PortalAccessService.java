package lk.timbertrack.sales.fr42_customer_portal.service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.sales.fr39_invoicing_payments.service.SalesLedgerService;
import lk.timbertrack.sales.fr39_invoicing_payments.service.SalesLedgerService.CustomerRef;
import lk.timbertrack.sales.fr42_customer_portal.api.dto.PortalAccessRow;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.UserRequest;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.UserResponse;
import lk.timbertrack.useraccess.fr02_user_management.service.UserService;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-42 staff side (S-24.9): who can use the customer portal. A customer's sign-in is a CUSTOMER user linked by
 * auth.users.customer_id, made and managed through user management (FR-02): the invite creates it and e-mails a
 * 24-hour code to set the password (or e-mails a new code), suspending deactivates it, reactivating restores it. The
 * state shown to staff is sales.customers.portal_access (NONE, INVITED, ACTIVE, SUSPENDED); reasons are audited (BR-09).
 */
@Service
public class PortalAccessService {

    /** BR-09: the same minimum as the frontend's ADJUSTMENT_REASON_MIN. */
    public static final int REASON_MIN = 10;
    /** Role of portal users. */
    public static final String CUSTOMER_ROLE = "CUSTOMER";

    private static final String ROWS = """
            SELECT c.customer_code, COALESCE(c.name, c.customer_code) AS name, c.type, c.contact_name, c.email,
                   COALESCE(c.portal_access, 'NONE') AS portal_access, c.portal_invited_at, c.on_hold
              FROM sales.customers c
             WHERE (CAST(:id AS bigint) IS NULL OR c.id = :id)
             ORDER BY lower(COALESCE(c.name, c.customer_code)), c.id
            """;

    private record Contact(String name, String contactName, String email, String phone, String access) {
    }

    private final NamedParameterJdbcTemplate jdbc;
    private final SalesLedgerService ledger;
    private final UserService users;
    private final AuditService audit;

    public PortalAccessService(NamedParameterJdbcTemplate jdbc, SalesLedgerService ledger, UserService users, AuditService audit) {
        this.jdbc = jdbc;
        this.ledger = ledger;
        this.users = users;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<PortalAccessRow> list() {
        return jdbc.query(ROWS, new MapSqlParameterSource("id", null), this::mapRow);
    }

    /**
     * Send (or resend) the invite to the customer's contact e-mail. The first invite makes the CUSTOMER user; later ones
     * e-mail a new code. A suspended customer must be reactivated first (WRONG_STATUS).
     */
    @Transactional
    public PortalAccessRow invite(String customerCode) {
        CustomerRef ref = ledger.customerRef(customerCode);
        Contact c = lock(ref.id());
        if (c.email() == null || c.email().isBlank()) {
            throw new ApiException(PortalErrorCode.NO_EMAIL, ref.name() + " has no contact e-mail to invite", Map.of("field", "contactEmail"));
        }
        if ("SUSPENDED".equals(c.access())) {
            throw new ApiException(PortalErrorCode.WRONG_STATUS, "Reactivate the portal access of " + ref.name() + " first");
        }
        Long user = portalUser(ref.id());
        if (user == null) {
            List<Long> taken = jdbc.queryForList("SELECT id FROM auth.users WHERE email = :email",
                    new MapSqlParameterSource("email", c.email().trim()), Long.class);
            if (!taken.isEmpty()) {
                throw new ApiException(PortalErrorCode.EMAIL_IN_USE, c.email().trim() + " already belongs to another user",
                        Map.of("field", "contactEmail"));
            }
            String fullName = c.contactName() == null || c.contactName().isBlank() ? c.name() : c.contactName().trim();
            user = users.create(new UserRequest(c.email().trim(), fullName, null, c.phone(), null, "en", ref.id(), false, null, CUSTOMER_ROLE,
                    null, true, true, false, null)).id();
        } else {
            users.resendInvite(user);
        }
        jdbc.update("""
                UPDATE sales.customers
                   SET portal_access = CASE WHEN portal_access = 'ACTIVE' THEN 'ACTIVE' ELSE 'INVITED' END,
                       portal_invited_at = now(), updated_at = now(), version = version + 1
                 WHERE id = :id
                """, new MapSqlParameterSource("id", ref.id()));
        audit.record("PORTAL_INVITE", "sales.customers", ref.id(), Map.of("portalAccess", c.access()),
                Map.of("to", c.email().trim(), "userId", user));
        return row(ref.id());
    }

    /** Stop the customer's portal sign-in. Their user is deactivated, which also ends open sessions. */
    @Transactional
    public void suspend(String customerCode, String reasonText) {
        String reason = reason(reasonText);
        CustomerRef ref = ledger.customerRef(customerCode);
        Contact c = lock(ref.id());
        if ("SUSPENDED".equals(c.access())) {
            throw new ApiException(PortalErrorCode.WRONG_STATUS, "Portal access of " + ref.name() + " is already suspended");
        }
        Long user = portalUser(ref.id());
        if (user != null) {
            UserResponse u = users.get(user);
            if (!"DEACTIVATED".equals(u.status())) {
                users.deactivate(user, new ActionRequest(u.version(), reason));
            }
        }
        setAccess(ref.id(), "SUSPENDED");
        audit.record("PORTAL_SUSPEND", "sales.customers", ref.id(), Map.of("portalAccess", c.access()),
                Map.of("portalAccess", "SUSPENDED", "reason", reason));
    }

    /** Restore a suspended customer's access: ACTIVE if they have signed in before, INVITED if invited, else NONE. */
    @Transactional
    public void reactivate(String customerCode, String reasonText) {
        String reason = reason(reasonText);
        CustomerRef ref = ledger.customerRef(customerCode);
        Contact c = lock(ref.id());
        if (!"SUSPENDED".equals(c.access())) {
            throw new ApiException(PortalErrorCode.WRONG_STATUS, "Portal access of " + ref.name() + " is not suspended");
        }
        Long user = portalUser(ref.id());
        String access = "NONE";
        if (user != null) {
            UserResponse u = users.get(user);
            if ("DEACTIVATED".equals(u.status())) {
                users.reactivate(user, new ActionRequest(u.version(), reason));
            }
            access = u.lastLoginAt() != null ? "ACTIVE" : "INVITED";
        }
        setAccess(ref.id(), access);
        audit.record("PORTAL_REACTIVATE", "sales.customers", ref.id(), Map.of("portalAccess", "SUSPENDED"),
                Map.of("portalAccess", access, "reason", reason));
    }

    // ---- helpers ------------------------------------------------------------------------------------------------------

    private PortalAccessRow row(long customerId) {
        return jdbc.query(ROWS, new MapSqlParameterSource("id", customerId), this::mapRow).get(0);
    }

    private PortalAccessRow mapRow(ResultSet rs, int n) throws SQLException {
        Timestamp invited = rs.getTimestamp("portal_invited_at");
        return new PortalAccessRow(rs.getString("customer_code"), rs.getString("name"), rs.getString("type"), rs.getString("contact_name"),
                rs.getString("email"), rs.getString("portal_access"), invited == null ? null : invited.toInstant(), rs.getBoolean("on_hold"));
    }

    private Contact lock(long customerId) {
        return jdbc.query("""
                SELECT COALESCE(name, customer_code) AS name, contact_name, email, phone, COALESCE(portal_access, 'NONE') AS access
                  FROM sales.customers WHERE id = :id FOR NO KEY UPDATE
                """, new MapSqlParameterSource("id", customerId), (rs, n) -> new Contact(rs.getString("name"), rs.getString("contact_name"),
                rs.getString("email"), rs.getString("phone"), rs.getString("access"))).get(0);
    }

    private Long portalUser(long customerId) {
        return jdbc.queryForList("SELECT id FROM auth.users WHERE customer_id = :id", new MapSqlParameterSource("id", customerId), Long.class)
                .stream().findFirst().orElse(null);
    }

    private void setAccess(long customerId, String access) {
        jdbc.update("UPDATE sales.customers SET portal_access = :access, updated_at = now(), version = version + 1 WHERE id = :id",
                new MapSqlParameterSource("id", customerId).addValue("access", access));
    }

    private static String reason(String text) {
        String why = text == null ? "" : text.trim();
        if (why.length() < REASON_MIN) {
            throw new ApiException(PortalErrorCode.REASON_REQUIRED, "BR-09: give a reason of at least " + REASON_MIN + " characters",
                    Map.of("field", "reason", "min", REASON_MIN));
        }
        return why;
    }
}
