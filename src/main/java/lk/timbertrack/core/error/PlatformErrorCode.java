package lk.timbertrack.core.error;

/** Error codes owned by the platform (core). Full list with meanings: docs/05-error-codes.md. */
public enum PlatformErrorCode implements ErrorCode {
    VALIDATION_FAILED(400),
    UNAUTHENTICATED(401),
    BAD_CREDENTIALS(401),
    FORBIDDEN(403),
    CSRF_INVALID(403),
    ACCOUNT_DISABLED(403),
    NOT_FOUND(404),
    METHOD_NOT_ALLOWED(405),
    VERSION_CONFLICT(409),
    DATA_CONFLICT(409),
    INVALID_STATUS(409),
    IDEMPOTENCY_IN_PROGRESS(409),
    FILE_TOO_LARGE(413),
    FILE_TYPE_NOT_ALLOWED(415),
    IDEMPOTENCY_KEY_REUSED(422),
    ACCOUNT_LOCKED(423),
    RATE_LIMITED(429),
    INTERNAL_ERROR(500),
    NOT_IMPLEMENTED(501);

    private final int httpStatus;

    PlatformErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
