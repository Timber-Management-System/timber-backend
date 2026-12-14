package lk.timbertrack.admin.fr56_notifications.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.admin.fr56_notifications.service.NotificationsExtrasService;
import lk.timbertrack.core.web.ApiPaths;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-56 Notifications: report, search, print and workflow endpoints (see NotificationsExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-56 Notifications")
public class NotificationsExtrasController {

    private final NotificationsExtrasService service;

    public NotificationsExtrasController(NotificationsExtrasService service) {
        this.service = service;
    }

    @PostMapping("/notifications/read-all")
    @Operation(summary = "Mark all of the current user's notifications as read", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-56 is done.")
    public JsonNode readAll(@RequestBody(required = false) JsonNode body) {
        return service.readAll(body);
    }

    @GetMapping("/notifications/unread-count")
    @Operation(summary = "Number of unread notifications for the bell icon", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-56 is done.")
    public JsonNode unreadCount(@RequestParam Map<String, String> params) {
        return service.unreadCount(params);
    }
}
