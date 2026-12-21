package lk.timbertrack.core.dev;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lk.timbertrack.core.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dev profile only: makes sure the shared dev accounts exist and can sign in, on every start-up.
 *
 * <ul>
 *   <li>{@code admin@timbertrack.local}: ADMIN, every area with create, read, update and approve.</li>
 *   <li>{@code checker@timbertrack.local}: a second ADMIN, to approve what the first one entered (BR-07 maker-checker).</li>
 *   <li>One account per active staff role, e.g. {@code forestry-supervisor@timbertrack.local}, to see each role's screens.</li>
 *   <li>{@code customer@timbertrack.local}: a CUSTOMER linked to the dev customer DEV-CUST-001, for the portal (FR-42).</li>
 * </ul>
 *
 * Every account uses the password from TT_DEV_ADMIN_PASSWORD (see .env.example). With {@code reset-on-start} on (the
 * default) each start also repairs them: the password is set back, the account is unlocked and active, a forced password
 * change and any authenticator (MFA) set-up are cleared, and the role is added again. Other users are never touched.
 * This class never runs outside the dev profile.
 */
@Component
@Profile("dev")
public class DevDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    static final String DOMAIN = "@timbertrack.local";
    static final String CHECKER_EMAIL = "checker" + DOMAIN;
    static final String CUSTOMER_EMAIL = "customer" + DOMAIN;
    static final String DEV_CUSTOMER_CODE = "DEV-CUST-001";

    /** One dev account: who it is and the role it gets. customerCode links a CUSTOMER account to its customer. */
    record Account(String email, String fullName, String employeeId, String role, String customerCode) {
    }

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties props;

    public DevDataSeeder(JdbcTemplate jdbc, PasswordEncoder passwordEncoder, AppProperties props) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
        this.props = props;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        AppProperties.Dev dev = props.dev();
        if (dev == null || dev.adminPassword() == null || dev.adminPassword().isBlank()) {
            log.warn("Dev accounts not created: set TT_DEV_ADMIN_PASSWORD in .env");
            return;
        }
        List<Account> accounts = accounts(dev);
        String hash = passwordEncoder.encode(dev.adminPassword());
        boolean reset = dev.resetOnStart() == null || dev.resetOnStart();
        for (Account account : accounts) {
            ensure(account, hash, reset);
        }
        StringBuilder list = new StringBuilder();
        accounts.forEach(a -> list.append(String.format("%n    %-42s %s", a.email(), a.role())));
        log.info("Dev accounts ready (password from TT_DEV_ADMIN_PASSWORD{}):{}", reset ? ", reset on start" : "", list);
    }

    /** The admin, the checker, one account per active staff role and the portal customer. */
    List<Account> accounts(AppProperties.Dev dev) {
        List<Account> accounts = new ArrayList<>();
        accounts.add(new Account(dev.adminEmail(), "Dev Admin", "DEV-ADMIN", "ADMIN", null));
        accounts.add(new Account(CHECKER_EMAIL, "Dev Checker", "DEV-CHECKER", "ADMIN", null));
        if (dev.roleAccounts() == null || dev.roleAccounts()) {
            jdbc.query("""
                    SELECT code, COALESCE(name, code) AS name FROM auth.roles
                     WHERE active AND code NOT IN ('ADMIN', 'CUSTOMER') ORDER BY code
                    """, rs -> {
                String code = rs.getString("code");
                accounts.add(new Account(code.toLowerCase(Locale.ROOT).replace('_', '-') + DOMAIN, "Dev " + rs.getString("name"),
                        "DEV-" + code.replace('_', '-'), code, null));
            });
            accounts.add(new Account(CUSTOMER_EMAIL, "Dev Customer", null, "CUSTOMER", DEV_CUSTOMER_CODE));
        }
        return accounts;
    }

    private void ensure(Account a, String hash, boolean reset) {
        Long customerId = a.customerCode() == null ? null : devCustomer(a.customerCode());
        List<Long> found = jdbc.queryForList("SELECT id FROM auth.users WHERE email = ?", Long.class, a.email());
        long id;
        if (found.isEmpty()) {
            id = jdbc.queryForObject("""
                    INSERT INTO auth.users (email, full_name, password_hash, status, mfa_required, password_changed, employee_id,
                                            customer_id, must_change_password)
                    VALUES (?, ?, ?, 'ACTIVE', false, now(),
                            (SELECT CAST(? AS text) WHERE NOT EXISTS (SELECT 1 FROM auth.users WHERE lower(employee_id) = lower(?))),
                            ?, false)
                    RETURNING id
                    """, Long.class, a.email(), a.fullName(), hash, a.employeeId(), a.employeeId(), customerId);
        } else {
            id = found.get(0);
            if (reset) {
                jdbc.update("""
                        UPDATE auth.users SET password_hash = ?, status = 'ACTIVE', failed_count = 0, locked_until = NULL,
                               mfa_required = false, must_change_password = false, password_changed = now(),
                               customer_id = COALESCE(customer_id, ?), version = version + 1, updated_at = now()
                         WHERE id = ?
                        """, hash, customerId, id);
                jdbc.update("""
                        UPDATE auth.user_mfa SET enabled = false, secret_enc = NULL, enrolled_at = NULL, recovery_hashes = NULL,
                               version = version + 1, updated_at = now()
                         WHERE user_id = ? AND (enabled OR secret_enc IS NOT NULL)
                        """, id);
            }
        }
        jdbc.update("""
                INSERT INTO auth.user_roles (user_id, role_id)
                SELECT ?, r.id FROM auth.roles r
                 WHERE r.code = ? AND NOT EXISTS (SELECT 1 FROM auth.user_roles ur WHERE ur.user_id = ? AND ur.role_id = r.id)
                """, id, a.role(), id);
    }

    /** The dev customer the portal account belongs to, created on first use with portal access on. */
    private Long devCustomer(String code) {
        List<Long> found = jdbc.queryForList("SELECT id FROM sales.customers WHERE customer_code = ?", Long.class, code);
        if (!found.isEmpty()) {
            return found.get(0);
        }
        return jdbc.queryForObject("""
                INSERT INTO sales.customers (customer_code, name, type, credit_limit, payment_terms_days, contact_name, email,
                                             phone, address, portal_access)
                VALUES (?, 'Dev Customer (Pvt) Ltd', 'LOCAL', 1000000, 30, 'Dev Customer', ?, '+94 11 000 0000',
                        'Colombo', 'ACTIVE')
                RETURNING id
                """, Long.class, code, CUSTOMER_EMAIL);
    }
}
