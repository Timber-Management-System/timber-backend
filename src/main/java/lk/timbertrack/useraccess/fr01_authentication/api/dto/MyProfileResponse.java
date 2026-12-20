package lk.timbertrack.useraccess.fr01_authentication.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * The signed-in user's own profile (S-13.7 My profile). mobile is the phone number; role is the main role, as in
 * GET /auth/me. notify holds the user's general channel choices (in-app, e-mail, SMS).
 */
public record MyProfileResponse(String fullName, String employeeId, String email, String mobile, String role, String siteTeam,
        String language, @JsonProperty("notify") Notify notifications) {

    /** Which channels the user wants notifications on. */
    public record Notify(boolean inApp, boolean email, boolean sms) {
    }
}
