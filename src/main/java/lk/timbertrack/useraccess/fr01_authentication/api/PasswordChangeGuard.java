package lk.timbertrack.useraccess.fr01_authentication.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.useraccess.fr01_authentication.service.AuthErrorCode;
import lk.timbertrack.useraccess.fr01_authentication.service.AuthService;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * FR-01.12: a user flagged "must change password" can only use /api/v1/auth/** (me, change password, sign out)
 * until they change it. Every other API call answers 403 PASSWORD_CHANGE_REQUIRED. The flag is set in the session
 * at sign-in, so this check costs no database query.
 */
public class PasswordChangeGuard implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        HttpSession session = request.getSession(false);
        if (session != null && Boolean.TRUE.equals(session.getAttribute(AuthService.MUST_CHANGE_ATTR))) {
            throw new ApiException(AuthErrorCode.PASSWORD_CHANGE_REQUIRED, "Change your password before you continue");
        }
        return true;
    }
}
