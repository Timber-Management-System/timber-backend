package lk.timbertrack.core.error;

/** 404 NOT_FOUND for a record id that does not exist (or that the user may not see). */
public class NotFoundException extends ApiException {

    public NotFoundException(String what, Object id) {
        super(PlatformErrorCode.NOT_FOUND, what + " " + id + " was not found");
    }
}
