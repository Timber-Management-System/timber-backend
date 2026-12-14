package lk.timbertrack.admin.fr56_notifications.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.admin.fr56_notifications.api.dto.NotificationPreferenceRequest;
import lk.timbertrack.admin.fr56_notifications.api.dto.NotificationPreferenceResponse;
import lk.timbertrack.admin.fr56_notifications.service.NotificationPreferenceService;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-56 Notifications: REST endpoints for admin.notification_preferences.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/notifications/preferences")
@Tag(name = "FR-56 Notifications")
public class NotificationPreferenceController {

    private final NotificationPreferenceService service;

    public NotificationPreferenceController(NotificationPreferenceService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List notification preferences", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<NotificationPreferenceResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one notification preference")
    public NotificationPreferenceResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a notification preference", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public NotificationPreferenceResponse create(@Validated(OnCreate.class) @RequestBody NotificationPreferenceRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a notification preference", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public NotificationPreferenceResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody NotificationPreferenceRequest request) {
        return service.update(id, request);
    }
}
