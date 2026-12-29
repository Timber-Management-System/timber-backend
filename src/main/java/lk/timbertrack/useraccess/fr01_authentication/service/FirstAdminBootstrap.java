package lk.timbertrack.useraccess.fr01_authentication.service;

import lk.timbertrack.core.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * The first admin of a new server (test or production), in any profile.
 *
 * Off unless TT_BOOTSTRAP_ADMIN_EMAIL and TT_BOOTSTRAP_ADMIN_PASSWORD are both set. Then, at start-up, when no active user
 * holds the ADMIN role, it creates that admin with "must change password" on, so the password set in the server's
 * settings is only good for the first sign-in. It never changes an existing user. Remove both values once the admin
 * exists. The dev profile does not need it: core/dev/DevDataSeeder makes the dev accounts.
 */
@Component
public class FirstAdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(FirstAdminBootstrap.class);

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties props;

    public FirstAdminBootstrap(JdbcTemplate jdbc, PasswordEncoder passwordEncoder, AppProperties props) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
        this.props = props;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        AppProperties.Bootstrap b = props.bootstrap();
        if (b == null || isBlank(b.adminEmail()) || isBlank(b.adminPassword())) {
            return;
        }
        String email = b.adminEmail().trim();
        if (!PasswordPolicy.isValid(b.adminPassword())) {
            log.error("First admin not created: TT_BOOTSTRAP_ADMIN_PASSWORD is too weak. {}", PasswordPolicy.RULE);
            return;
        }
        Boolean hasAdmin = jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM auth.users u JOIN auth.user_roles ur ON ur.user_id = u.id
                                 JOIN auth.roles r ON r.id = ur.role_id AND r.code = 'ADMIN'
                                WHERE u.status = 'ACTIVE')
                """, Boolean.class);
        if (Boolean.TRUE.equals(hasAdmin)) {
            log.info("First admin bootstrap skipped: an active admin exists. Remove TT_BOOTSTRAP_ADMIN_* from the settings.");
            return;
        }
        Integer taken = jdbc.queryForObject("SELECT count(*) FROM auth.users WHERE email = ?", Integer.class, email);
        if (taken != null && taken > 0) {
            log.error("First admin not created: {} is already a user without the ADMIN role. Pick another e-mail.", email);
            return;
        }
        Long id = jdbc.queryForObject("""
                INSERT INTO auth.users (email, full_name, password_hash, status, mfa_required, password_changed, must_change_password)
                VALUES (?, 'Administrator', ?, 'ACTIVE', false, now(), true) RETURNING id
                """, Long.class, email, passwordEncoder.encode(b.adminPassword()));
        jdbc.update("INSERT INTO auth.user_roles (user_id, role_id) SELECT ?, id FROM auth.roles WHERE code = 'ADMIN'", id);
        log.warn("First admin created: {}. Sign in, change the password, then remove TT_BOOTSTRAP_ADMIN_* from the settings.",
                email);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
