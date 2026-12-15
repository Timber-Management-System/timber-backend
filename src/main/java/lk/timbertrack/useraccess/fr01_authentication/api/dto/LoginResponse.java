package lk.timbertrack.useraccess.fr01_authentication.api.dto;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/**
 * Answer of POST /auth/login and POST /auth/mfa/verify.
 * next = DONE: signed in, the {@link MeResponse} fields follow. next = MFA: the password was right, now send the
 * authenticator or backup code to POST /auth/mfa/verify (only "next" is returned).
 */
public record LoginResponse(String next, @JsonUnwrapped MeResponse user) {

    public static LoginResponse done(MeResponse user) {
        return new LoginResponse("DONE", user);
    }

    public static LoginResponse mfa() {
        return new LoginResponse("MFA", null);
    }
}
