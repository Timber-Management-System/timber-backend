package lk.timbertrack.useraccess.fr01_authentication.api;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.ChangePasswordRequest;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.CsrfResponse;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.LoginRequest;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.MeResponse;
import lk.timbertrack.useraccess.fr01_authentication.service.AuthService;
import lk.timbertrack.core.error.NotImplementedYetException;
import lk.timbertrack.core.web.ApiPaths;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-01 Authentication. Frontend flow: GET /auth/csrf (sets the XSRF-TOKEN cookie), then POST /auth/login with
 * header X-XSRF-TOKEN. The tms_session cookie then signs every request. GET /auth/me returns roles and permissions.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/auth")
@Tag(name = "FR-01 Authentication")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @GetMapping("/csrf")
    @Operation(summary = "Get a CSRF token (also sets the XSRF-TOKEN cookie)")
    public CsrfResponse csrf(CsrfToken token) {
        return new CsrfResponse(token.getHeaderName(), token.getToken());
    }

    @PostMapping("/login")
    @Operation(summary = "Sign in with e-mail and password")
    public MeResponse login(@Valid @RequestBody LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
        return auth.login(body, request, response);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Sign out (ends the session)")
    public void logout(HttpServletRequest request) {
        auth.logout(request);
    }

    @GetMapping("/me")
    @Operation(summary = "The signed-in user, roles and permissions")
    public MeResponse me() {
        return auth.me();
    }

    @PostMapping("/password/change")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Change my password")
    public void changePassword(@Valid @RequestBody ChangePasswordRequest body) {
        auth.changePassword(body);
    }

    @PostMapping("/password/forgot")
    @Operation(summary = "Send a password reset e-mail (not built yet)")
    public JsonNode forgotPassword(@RequestBody(required = false) JsonNode body) {
        // TODO(FR-01): create a random token, store only its SHA-256 in auth.password_reset_tokens (expires in 30 min),
        // e-mail the link. Always answer 202 so nobody can find out which e-mails exist.
        throw new NotImplementedYetException("FR-01", "forgot password");
    }

    @PostMapping("/password/reset")
    @Operation(summary = "Set a new password with a reset token (not built yet)")
    public JsonNode resetPassword(@RequestBody(required = false) JsonNode body) {
        // TODO(FR-01): look up the token hash, check expires_at and used_at, set the password, mark the token used.
        throw new NotImplementedYetException("FR-01", "reset password");
    }

    @PostMapping("/mfa/enrol")
    @Operation(summary = "Start TOTP (authenticator app) enrolment (not built yet)")
    public JsonNode enrolMfa(@RequestBody(required = false) JsonNode body) {
        // TODO(FR-01): dev.samstevens.totp is already a dependency. Store the secret encrypted in auth.user_mfa.
        throw new NotImplementedYetException("FR-01", "MFA enrolment");
    }

    @PostMapping("/mfa/verify")
    @Operation(summary = "Check a TOTP code (not built yet)")
    public JsonNode verifyMfa(@RequestBody(required = false) JsonNode body) {
        throw new NotImplementedYetException("FR-01", "MFA verification");
    }
}
