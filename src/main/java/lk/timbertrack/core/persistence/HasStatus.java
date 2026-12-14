package lk.timbertrack.core.persistence;

/** Entities with a status column. CrudService.transition(...) uses it for workflow actions. */
public interface HasStatus {

    String getStatus();

    void setStatus(String status);
}
