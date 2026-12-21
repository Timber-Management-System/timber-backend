package lk.timbertrack.useraccess.fr01_authentication.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.List;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.ChangePasswordRequest;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.CsrfResponse;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.DeviceSessionResponse;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.ForgotPasswordRequest;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.LoginRequest;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.LoginResponse;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.MeResponse;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.MfaEnrolResponse;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.MfaVerifyRequest;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.MyProfileRequest;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.MyProfileResponse;
import lk.timbertrack.useraccess.fr01_authentication.api.dto.ResetPasswordRequest;
import lk.timbertrack.useraccess.fr01_authentication.service.AuthService;
import lk.timbertrack.useraccess.fr01_authentication.service.PasswordResetService;
import lk.timbertrack.useraccess.fr01_authentication.service.ProfileService;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-01 Authentication. Frontend flow: GET /auth/csrf (sets the XSRF-TOKEN cookie), then POST /auth/login with
 * header X-XSRF-TOKEN. If the answer is next = MFA, POST /auth/mfa/verify with the authenticator code. The
 * tms_session cookie then signs every request. GET /auth/me returns the user, roles and permissions.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/auth")
@Tag(name = "FR-01 Authentication")
public class AuthController {

    private final AuthService auth;
    private final PasswordResetService reset;
    private final ProfileService profile;

    public AuthController(AuthService auth, PasswordResetService reset, ProfileService profile) {
        this.auth = auth;
        this.reset = reset;
        this.profile = profile;
    }

    @GetMapping("/csrf")
    @Operation(summary = "Get a CSRF token (also sets the XSRF-TOKEN cookie)")
    public CsrfResponse csrf(CsrfToken token) {
        return new CsrfResponse(token.getHeaderName(), token.getToken());
    }

    @PostMapping("/login")
    @Operation(summary = "Sign in with e-mail or employee ID and password",
            description = "next = DONE: signed in (user fields follow). next = MFA: send the authenticator code to /auth/mfa/verify.")
    public LoginResponse login(@Valid @RequestBody LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
        return auth.login(body, request, response);
    }

    @PostMapping("/mfa/verify")
    @Operation(summary = "Send the authenticator or backup code",
            description = "During sign-in it finishes the sign-in. When signed in after /auth/mfa/enrol it switches MFA on.")
    public LoginResponse verifyMfa(@Valid @RequestBody MfaVerifyRequest body, HttpServletRequest request, HttpServletResponse response) {
        return auth.verifyMfa(body, request, response);
    }

    @PostMapping("/mfa/enrol")
    @Operation(summary = "Start authenticator (TOTP) set-up: QR code, secret and backup codes, shown once")
    public MfaEnrolResponse enrolMfa() {
        return auth.enrolMfa();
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

    @GetMapping("/me/profile")
    @Operation(summary = "My profile (S-13.7)")
    public MyProfileResponse myProfile() {
        return profile.profile();
    }

    @PutMapping("/me/profile")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Change my mobile number, language and notification channels")
    public void saveMyProfile(@Valid @RequestBody MyProfileRequest body) {
        profile.saveProfile(body);
    }

    @GetMapping("/sessions")
    @Operation(summary = "The devices I am signed in on")
    public List<DeviceSessionResponse> sessions(HttpServletRequest request) {
        return profile.sessions(request);
    }

    @PostMapping("/sessions/{id}/sign-out")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Sign out one of my other devices")
    public void signOutSession(@PathVariable String id, HttpServletRequest request) {
        profile.signOut(id, request);
    }

    @PostMapping("/password/change")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Change my password")
    public void changePassword(@Valid @RequestBody ChangePasswordRequest body, HttpServletRequest request) {
        auth.changePassword(body, request);
    }

    @PostMapping("/password/forgot")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "E-mail a 6-digit reset code (same answer whether or not the e-mail exists)")
    public void forgotPassword(@Valid @RequestBody ForgotPasswordRequest body, HttpServletRequest request) {
        reset.forgot(body.email(), request.getRemoteAddr());
    }

    @PostMapping("/password/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Set a new password with the e-mailed code")
    public void resetPassword(@Valid @RequestBody ResetPasswordRequest body, HttpServletRequest request) {
        reset.reset(body.email(), body.code(), body.newPassword(), request.getRemoteAddr());
    }
}
