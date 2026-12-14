package lk.timbertrack.core.error;

/** Throw this to return an error to the client: {@code throw new ApiException(SomeCode.X, "message")}. */
public class ApiException extends RuntimeException {

    private final transient ErrorCode code;

    public ApiException(ErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    public ErrorCode getCode() {
        return code;
    }
}
