package lk.timbertrack.admin.fr56_notifications.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.admin.fr56_notifications.api.dto.MarkReadRequest;
import lk.timbertrack.admin.fr56_notifications.api.dto.NotificationPreferencesView;
import lk.timbertrack.admin.fr56_notifications.api.dto.NotificationView;
import lk.timbertrack.admin.fr56_notifications.api.dto.UnreadCountResponse;
import lk.timbertrack.admin.fr56_notifications.service.NotificationPreferenceService;
import lk.timbertrack.admin.fr56_notifications.service.NotificationService;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-56 Notifications of the signed-in user (SDD 10.3: permission "own"). Every query is limited to the user in
 * the session, so nobody can read or change another user's notifications or choices (SEC-10).
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/notifications")
@Tag(name = "FR-56 Notifications")
public class NotificationController {

    private final NotificationService service;
    private final NotificationPreferenceService preferences;

    public NotificationController(NotificationService service, NotificationPreferenceService preferences) {
        this.service = service;
        this.preferences = preferences;
    }

    @GetMapping
    @Operation(summary = "My notifications, newest first", description = "Filters: unread=true, module. 1-based paging.")
    public PageResponse<NotificationView> list(@RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize, @RequestParam(required = false) Boolean unread,
            @RequestParam(required = false) String module) {
        return service.mine(new PageQuery(page, pageSize, null, null), unread, module);
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Number of my unread notifications (the bell badge)")
    public UnreadCountResponse unreadCount() {
        return service.unreadCount();
    }

    @GetMapping("/menu-counts")
    @Operation(summary = "Sidebar badges by menu id, for the areas I may read (FR-56.3)")
    public Map<String, Long> menuCounts() {
        return service.menuCounts();
    }

    @PostMapping("/read")
    @Operation(summary = "Mark notifications read", description = "Body {\"ids\": [\"12\", \"13\"]} or {\"ids\": \"all\"}.")
    public UnreadCountResponse markRead(@RequestBody MarkReadRequest body) {
        return service.markRead(body);
    }

    @PostMapping("/read-all")
    @Operation(summary = "Mark all my notifications read")
    public UnreadCountResponse readAll() {
        return service.markRead(new MarkReadRequest(com.fasterxml.jackson.databind.node.TextNode.valueOf("all")));
    }

    @PostMapping("/clear")
    @Operation(summary = "Clear my notifications (hidden for me, kept in the log: BR-09)")
    public UnreadCountResponse clear() {
        return service.clear();
    }

    @GetMapping("/preferences/me")
    @Operation(summary = "My channels per event type and quiet hours (FR-56.4)")
    public NotificationPreferencesView myPreferences() {
        return preferences.mine();
    }

    @PutMapping("/preferences/me")
    @Operation(summary = "Save my channels per event type and quiet hours")
    public NotificationPreferencesView saveMyPreferences(@Validated @RequestBody NotificationPreferencesView body) {
        return preferences.saveMine(body);
    }

    @GetMapping("/{id}")
    @Operation(summary = "One of my notifications")
    public NotificationView get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping("/{id}/read")
    @Operation(summary = "Mark one of my notifications read")
    public NotificationView markOneRead(@PathVariable Long id) {
        return service.markOneRead(id);
    }
}
