package lk.timbertrack.core.reference;

import lk.timbertrack.core.time.CompanyClock;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/** Next reference number for a prefix, for example WO-2026-000042. Numbers restart every year. */
@Service
public class ReferenceGenerator {

    private final JdbcTemplate jdbc;

    public ReferenceGenerator(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public String next(String prefix) {
        int year = CompanyClock.today().getYear();
        Long value = jdbc.queryForObject("""
                INSERT INTO admin.reference_counters (prefix, year, last_value) VALUES (?, ?, 1)
                ON CONFLICT (prefix, year) DO UPDATE SET last_value = admin.reference_counters.last_value + 1
                RETURNING last_value
                """, Long.class, prefix, year);
        return String.format("%s-%d-%06d", prefix, year, value);
    }
}
