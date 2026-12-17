package lk.timbertrack.sales.fr42_customer_portal.api.dto;

import java.time.Instant;

/** S-24.9 One customer and their portal access. portalAccess: NONE, INVITED, ACTIVE or SUSPENDED. */
public record PortalAccessRow(String code, String name, String type, String contactName, String contactEmail, String portalAccess,
        Instant portalInvitedAt, boolean onHold) {
}
