package lk.timbertrack.admin.fr56_notifications.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.Map;

/**
 * The signed-in user's notification choices (frontend NotificationPreferences, screen S-21.7):
 * channels per event type and quiet hours ("HH:mm", 24 hour). Contact details come from the user profile.
 */
public record NotificationPreferencesView(@NotNull Map<String, @Valid ChannelChoice> events, @NotNull @Valid QuietHoursView quietHours) {

    /** In-app, e-mail and SMS for one event. */
    public record ChannelChoice(boolean inApp, boolean email, boolean sms) {
    }

    /** No e-mail or SMS between from and to (critical alerts excepted). from = to is not allowed. */
    public record QuietHoursView(
            boolean enabled,
            @NotNull @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "must be HH:mm") String from,
            @NotNull @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "must be HH:mm") String to) {
    }
}
