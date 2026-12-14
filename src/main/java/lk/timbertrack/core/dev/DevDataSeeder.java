package lk.timbertrack.core.dev;

import lk.timbertrack.core.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Dev profile only: when the database has no users, creates one admin so you can sign in.
 * E-mail and password come from TT_DEV_ADMIN_EMAIL / TT_DEV_ADMIN_PASSWORD (see .env.example).
 */
@Component
@Profile("dev")
public class DevDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties props;

    public DevDataSeeder(JdbcTemplate jdbc, PasswordEncoder passwordEncoder, AppProperties props) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
        this.props = props;
    }

    @Override
    public void run(ApplicationArguments args) {
        Integer users = jdbc.queryForObject("SELECT count(*) FROM auth.users", Integer.class);
        if (users != null && users > 0) {
            return;
        }
        Long id = jdbc.queryForObject("""
                INSERT INTO auth.users (email, full_name, password_hash, status, mfa_required, password_changed)
                VALUES (?, 'Dev Admin', ?, 'ACTIVE', false, now()) RETURNING id
                """, Long.class, props.dev().adminEmail(), passwordEncoder.encode(props.dev().adminPassword()));
        jdbc.update("INSERT INTO auth.user_roles (user_id, role_id) SELECT ?, id FROM auth.roles WHERE code = 'ADMIN'", id);
        log.info("Dev admin created: {} (password from TT_DEV_ADMIN_PASSWORD)", props.dev().adminEmail());
    }
}
