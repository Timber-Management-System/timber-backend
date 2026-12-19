package lk.timbertrack.useraccess.fr01_authentication.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * What a user may change on their own profile: mobile number, language and notification channels. Name, e-mail,
 * employee ID, role and site are set by an admin (FR-02).
 */
public record MyProfileRequest(
        @Size(max = 32) @Pattern(regexp = "^$|^[+0-9 ()-]{7,32}$", message = "Use digits, spaces, +, ( ) or -") String mobile,
        @NotNull @Pattern(regexp = "en|si|ta") String language,
        @JsonProperty("notify") @NotNull @Valid MyProfileResponse.Notify notifications) {
}
