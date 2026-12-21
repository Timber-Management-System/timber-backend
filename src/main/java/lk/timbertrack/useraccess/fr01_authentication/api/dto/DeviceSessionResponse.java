package lk.timbertrack.useraccess.fr01_authentication.api.dto;

import java.time.Instant;

/**
 * One signed-in device (S-13.7 Active sessions). id is a public reference to the session, never the session cookie value.
 * device is the browser and system from the User-Agent; location is the address it signed in from.
 */
public record DeviceSessionResponse(String id, String device, String location, Instant lastActive, boolean current) {
}
