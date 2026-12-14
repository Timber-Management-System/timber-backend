package lk.timbertrack.useraccess.fr01_authentication.api.dto;

/** GET /api/v1/auth/csrf: the header name to use and the token value (also set as the XSRF-TOKEN cookie). */
public record CsrfResponse(String headerName, String token) {
}
