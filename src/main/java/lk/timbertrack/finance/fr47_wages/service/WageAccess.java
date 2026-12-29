package lk.timbertrack.finance.fr47_wages.service;

import java.util.Set;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.security.Permissions;
import org.springframework.security.core.GrantedAuthority;

/**
 * Who may see wages (personal data), as the frontend's WagesPage: whoever enters or approves them (INVOICES_PAYMENTS
 * CREATE or APPROVE) and the Auditor. Reading invoices alone (for example Sales) is not enough.
 */
public final class WageAccess {

    private static final Set<String> READERS = Set.of(Permissions.authority(Area.INVOICES_PAYMENTS, Action.CREATE),
            Permissions.authority(Area.INVOICES_PAYMENTS, Action.APPROVE), Permissions.ROLE_PREFIX + "AUDITOR");

    private WageAccess() {
    }

    /** 401 when not signed in, 403 unless the user may see wages. */
    public static void requireReader() {
        var user = CurrentUser.get().orElseThrow(() -> new ApiException(PlatformErrorCode.UNAUTHENTICATED, "Please sign in"));
        if (user.getAuthorities().stream().map(GrantedAuthority::getAuthority).noneMatch(READERS::contains)) {
            throw new ApiException(PlatformErrorCode.FORBIDDEN, "Wages are shown to finance (enter or approve) and the Auditor only");
        }
    }
}
