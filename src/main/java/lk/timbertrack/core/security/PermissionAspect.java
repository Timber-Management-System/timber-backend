package lk.timbertrack.core.security;

import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Checks {@link RequirePermission} before the controller method runs: 401 if not signed in, 403 if not allowed. */
@Aspect
@Component
public class PermissionAspect {

    @Before("@annotation(permission)")
    public void check(RequirePermission permission) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            throw new ApiException(PlatformErrorCode.UNAUTHENTICATED, "Please sign in");
        }
        String needed = Permissions.authority(permission.area(), permission.action());
        boolean allowed = auth.getAuthorities().stream().anyMatch(a -> needed.equals(a.getAuthority()));
        if (!allowed) {
            throw new ApiException(PlatformErrorCode.FORBIDDEN,
                    "You need the " + permission.area() + ":" + permission.action() + " permission");
        }
    }
}
