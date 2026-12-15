package lk.timbertrack.useraccess.fr01_authentication.api.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * POST /api/v1/auth/login body. identifier = e-mail or employee ID (FR-01.1); the older field name "email" still works.
 * remember = keep the session for 30 days (FR-01.6).
 */
public record LoginRequest(
        @NotBlank @Size(max = 254) @JsonAlias("email") String identifier,
        @NotBlank @Size(max = 128) String password,
        Boolean remember) {
}
