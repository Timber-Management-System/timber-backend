package lk.timbertrack.core.error;

/**
 * 501 NOT_IMPLEMENTED. Generated placeholders throw this until the FR developer builds the endpoint.
 * Search the code for "NotImplementedYetException" to see what is left.
 */
public class NotImplementedYetException extends ApiException {

    public NotImplementedYetException(String requirement, String what) {
        super(PlatformErrorCode.NOT_IMPLEMENTED, requirement + ": " + what + " is not built yet");
    }
}
