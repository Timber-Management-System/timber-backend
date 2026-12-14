package lk.timbertrack.core.security;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/** Loads a user and their role permissions for sign-in (plain SQL so core does not depend on FR-01 code). */
@Service
public class AppUserDetailsService implements UserDetailsService {

    private final JdbcTemplate jdbc;

    public AppUserDetailsService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        List<Object[]> rows = jdbc.query(
                "SELECT id, email, full_name, password_hash, status, locked_until, customer_id FROM auth.users WHERE email = CAST(? AS citext)",
                (rs, i) -> new Object[] {rs.getLong("id"), rs.getString("email"), rs.getString("full_name"), rs.getString("password_hash"),
                    rs.getString("status"), rs.getTimestamp("locked_until"), rs.getObject("customer_id", Long.class)},
                email);
        if (rows.isEmpty()) {
            throw new UsernameNotFoundException("No user with this e-mail");
        }
        Object[] r = rows.get(0);
        Long id = (Long) r[0];
        Timestamp lockedUntil = (Timestamp) r[5];
        return new AppUserDetails(id, (String) r[1], (String) r[2], (String) r[3], (String) r[4],
                lockedUntil == null ? null : lockedUntil.toInstant(), (Long) r[6], authorities(id));
    }

    /** ROLE_<code> for each active role and PERM_<AREA>_<ACTION> for each allowed action. */
    public List<GrantedAuthority> authorities(Long userId) {
        List<GrantedAuthority> out = new ArrayList<>();
        jdbc.query("""
                SELECT r.code, rp.area, rp.can_create, rp.can_read, rp.can_update, rp.can_approve
                  FROM auth.user_roles ur
                  JOIN auth.roles r ON r.id = ur.role_id AND r.active
                  LEFT JOIN auth.role_permissions rp ON rp.role_id = r.id
                 WHERE ur.user_id = ?
                """, rs -> {
                    add(out, Permissions.ROLE_PREFIX + rs.getString("code"));
                    String area = rs.getString("area");
                    if (area != null) {
                        if (rs.getBoolean("can_create")) {
                            add(out, Permissions.PERM_PREFIX + area + "_CREATE");
                        }
                        if (rs.getBoolean("can_read")) {
                            add(out, Permissions.PERM_PREFIX + area + "_READ");
                        }
                        if (rs.getBoolean("can_update")) {
                            add(out, Permissions.PERM_PREFIX + area + "_UPDATE");
                        }
                        if (rs.getBoolean("can_approve")) {
                            add(out, Permissions.PERM_PREFIX + area + "_APPROVE");
                        }
                    }
                }, userId);
        return out;
    }

    private static void add(List<GrantedAuthority> list, String name) {
        if (list.stream().noneMatch(a -> a.getAuthority().equals(name))) {
            list.add(new SimpleGrantedAuthority(name));
        }
    }
}
