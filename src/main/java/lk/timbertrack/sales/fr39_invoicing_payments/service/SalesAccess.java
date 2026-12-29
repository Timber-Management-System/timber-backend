package lk.timbertrack.sales.fr39_invoicing_payments.service;

import java.util.Arrays;
import java.util.stream.Collectors;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.security.Permissions;
import org.springframework.security.core.GrantedAuthority;

/**
 * Permission checks for sales screens that two teams share. Sales officers (CUSTOMERS_SALES) and accountants
 * (INVOICES_PAYMENTS) both raise invoices and record payments, so these endpoints accept either permission, the same as
 * the frontend. Endpoints with a single permission use {@code @RequirePermission} as usual.
 */
public final class SalesAccess {

    /** One area and action, e.g. {@code of(Area.INVOICES_PAYMENTS, Action.CREATE)}. */
    public record Permission(Area area, Action action) {
    }

    private SalesAccess() {
    }

    public static Permission of(Area area, Action action) {
        return new Permission(area, action);
    }

    /** True when the signed-in user has the permission. */
    public static boolean has(Area area, Action action) {
        String wanted = Permissions.authority(area, action);
        return CurrentUser.get().map(u -> u.getAuthorities().stream().map(GrantedAuthority::getAuthority).anyMatch(wanted::equals))
                .orElse(false);
    }

    /** 401 when not signed in, 403 unless the user has at least one of the permissions. */
    public static void requireAny(Permission... permissions) {
        if (CurrentUser.get().isEmpty()) {
            throw new ApiException(PlatformErrorCode.UNAUTHENTICATED, "Please sign in");
        }
        if (Arrays.stream(permissions).noneMatch(p -> has(p.area(), p.action()))) {
            throw new ApiException(PlatformErrorCode.FORBIDDEN, "You need one of the permissions "
                    + Arrays.stream(permissions).map(p -> p.area() + ":" + p.action()).collect(Collectors.joining(", ")));
        }
    }
}
