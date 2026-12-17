package lk.timbertrack.finance.fr49_profitability.service;

import java.util.Set;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.security.Permissions;
import org.springframework.security.core.GrantedAuthority;

/**
 * Margins are commercially sensitive. As the frontend's ProfitabilityPage: finance (INVOICES_PAYMENTS CREATE or
 * APPROVE), management and owner (CUSTOMERS_SALES APPROVE) and the Auditor.
 */
public final class ProfitAccess {

    private static final Set<String> READERS = Set.of(Permissions.authority(Area.INVOICES_PAYMENTS, Action.CREATE),
            Permissions.authority(Area.INVOICES_PAYMENTS, Action.APPROVE), Permissions.authority(Area.CUSTOMERS_SALES, Action.APPROVE),
            Permissions.ROLE_PREFIX + "AUDITOR");

    private ProfitAccess() {
    }

    /** 401 when not signed in, 403 unless the user may see margins. */
    public static void requireReader() {
        var user = CurrentUser.get().orElseThrow(() -> new ApiException(PlatformErrorCode.UNAUTHENTICATED, "Please sign in"));
        if (user.getAuthorities().stream().map(GrantedAuthority::getAuthority).noneMatch(READERS::contains)) {
            throw new ApiException(PlatformErrorCode.FORBIDDEN, "Margins are shown to finance, management, the owner and the Auditor only");
        }
    }
}
