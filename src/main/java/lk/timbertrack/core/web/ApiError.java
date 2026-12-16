package lk.timbertrack.core.web;

import java.util.List;
import java.util.Map;

/**
 * The one error body the API returns: {"code", "message", "fieldErrors", "traceId", "details"}.
 * traceId is also sent as the X-Trace-Id header and appears in the server log line for the request.
 * details is optional: figures the screen shows with the message, for example {"availableM3": 12.5} for QUOTA_EXCEEDED.
 */
public record ApiError(String code, String message, List<FieldErrorItem> fieldErrors, String traceId, Map<String, Object> details) {

    public ApiError(String code, String message, List<FieldErrorItem> fieldErrors, String traceId) {
        this(code, message, fieldErrors, traceId, null);
    }

    /** One invalid field, for example {"field": "permitNo", "message": "must not be blank"}. */
    public record FieldErrorItem(String field, String message) {
    }
}
