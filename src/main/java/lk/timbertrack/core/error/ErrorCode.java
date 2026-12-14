package lk.timbertrack.core.error;

/**
 * An error code the API can return in {@code ApiError.code}. Each module keeps its own enum that implements this
 * (platform codes in {@link PlatformErrorCode}, business rule codes in BusinessRuleCode). Pure Java on purpose.
 */
public interface ErrorCode {

    /** The code the frontend sees, for example VERSION_CONFLICT. Enums get this from Enum.name(). */
    String name();

    /** HTTP status for this code, for example 409. */
    int httpStatus();
}
