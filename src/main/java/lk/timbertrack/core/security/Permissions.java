package lk.timbertrack.core.security;

/** Authority names: PERM_<AREA>_<ACTION> for permissions and ROLE_<CODE> for roles. */
public final class Permissions {

    public static final String PERM_PREFIX = "PERM_";
    public static final String ROLE_PREFIX = "ROLE_";

    private Permissions() {
    }

    public static String authority(Area area, Action action) {
        return PERM_PREFIX + area.name() + "_" + action.name();
    }

    /** PERM_TRANSPORT_UPDATE becomes TRANSPORT:UPDATE (the form sent to the frontend). */
    public static String display(String authority) {
        String body = authority.substring(PERM_PREFIX.length());
        int cut = body.lastIndexOf('_');
        return body.substring(0, cut) + ":" + body.substring(cut + 1);
    }
}
