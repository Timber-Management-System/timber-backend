package lk.timbertrack.core.error;

import java.util.Map;

/** Throw this to return an error to the client: {@code throw new ApiException(SomeCode.X, "message")}. */
public class ApiException extends RuntimeException {

    private final transient ErrorCode code;
    private final transient Map<String, Object> details;

    public ApiException(ErrorCode code, String message) {
        this(code, message, null);
    }

    /** details are sent as the body's "details" object, for figures the screen shows with the message. */
    public ApiException(ErrorCode code, String message, Map<String, Object> details) {
        super(message);
        this.code = code;
        this.details = details == null || details.isEmpty() ? null : Map.copyOf(details);
    }

    public ErrorCode getCode() {
        return code;
    }

    public Map<String, Object> getDetails() {
        return details;
    }
}
