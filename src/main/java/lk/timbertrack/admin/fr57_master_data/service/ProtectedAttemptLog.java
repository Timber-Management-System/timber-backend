package lk.timbertrack.admin.fr57_master_data.service;

import lk.timbertrack.core.security.CurrentUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * BR-02: keeps a record of every refused attempt to use a protected species. The callers throw right after, so this
 * writes in its own transaction and survives their rollback.
 */
@Component
public class ProtectedAttemptLog {

    /** Where the attempt was made. */
    public enum Source {
        FELLING_PERMIT,
        TREE_APPROVAL,
        FELLED_TREE,
        OFFLINE_CAPTURE
    }

    private final JdbcTemplate jdbc;

    public ProtectedAttemptLog(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Long speciesId, Source source, String reference) {
        if (speciesId == null) {
            return;
        }
        Long me = CurrentUser.idOrNull();
        jdbc.update("INSERT INTO site.protected_attempts (species_id, source, reference, created_by, updated_by) VALUES (?, ?, ?, ?, ?)",
                speciesId, source.name(), reference, me, me);
    }

    /** The same for a surveyed tree: its species and tag are read from the tree. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordTree(Long treeId, Source source) {
        Long me = CurrentUser.idOrNull();
        jdbc.update("""
                INSERT INTO site.protected_attempts (species_id, source, reference, created_by, updated_by)
                SELECT species_id, ?, tag_no, ?, ? FROM site.trees WHERE id = ? AND species_id IS NOT NULL
                """, source.name(), me, me, treeId);
    }
}
