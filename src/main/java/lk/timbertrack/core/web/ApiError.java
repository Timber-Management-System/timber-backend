package lk.timbertrack.core.web;

import java.util.List;

/**
 * The one error body the API returns: {"code", "message", "fieldErrors", "traceId"}.
 * traceId is also sent as the X-Trace-Id header and appears in the server log line for the request.
 */
public record ApiError(String code, String message, List<FieldErrorItem> fieldErrors, String traceId) {

    /** One invalid field, for example {"field": "permitNo", "message": "must not be blank"}. */
    public record FieldErrorItem(String field, String message) {
    }
}
