package lk.timbertrack.core.security;

/** What a permission allows inside an area. There is no DELETE (BR-09). */
public enum Action {
    CREATE,
    READ,
    UPDATE,
    APPROVE
}
