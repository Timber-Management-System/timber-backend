package lk.timbertrack.core.security;

/** Permission areas (SRS). A role gets CREATE / READ / UPDATE / APPROVE per area in auth.role_permissions. */
public enum Area {
    LICENCES_PERMITS,
    TREES_FELLING,
    TRANSPORT,
    PRODUCTION,
    INVENTORY,
    CUSTOMERS_SALES,
    INVOICES_PAYMENTS,
    PROCUREMENT,
    REPORTS,
    USERS_SETTINGS
}
