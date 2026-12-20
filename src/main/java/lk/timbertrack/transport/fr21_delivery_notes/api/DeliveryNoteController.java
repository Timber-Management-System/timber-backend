package lk.timbertrack.transport.fr21_delivery_notes.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.transport.fr21_delivery_notes.api.dto.DeliveryNoteRequest;
import lk.timbertrack.transport.fr21_delivery_notes.api.dto.DeliveryNoteResponse;
import lk.timbertrack.transport.fr21_delivery_notes.api.dto.DeliveryNoteView;
import lk.timbertrack.transport.fr21_delivery_notes.service.DeliveryNotePageService;
import lk.timbertrack.transport.fr21_delivery_notes.service.DeliveryNoteService;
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
 * FR-21 Delivery notes: REST endpoints for transport.delivery_notes.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/transport/delivery-notes")
@Tag(name = "FR-21 Delivery notes")
public class DeliveryNoteController {

    private final DeliveryNoteService service;
    private final DeliveryNotePageService notes;

    public DeliveryNoteController(DeliveryNoteService service, DeliveryNotePageService notes) {
        this.service = service;
        this.notes = notes;
    }

    @GetMapping
    @RequirePermission(area = Area.TRANSPORT, action = Action.READ)
    @Operation(summary = "List delivery notes", description = "Newest first, each built from its dispatched trip (FR-20). 1-based paging: "
            + "page, pageSize (max 100), sort=field,asc|desc, q=note, trip, permit, vehicle or driver, tripId.")
    public PageResponse<DeliveryNoteView> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return notes.list(page, params);
    }

    @GetMapping("/{noteNo}")
    @RequirePermission(area = Area.TRANSPORT, action = Action.READ)
    @Operation(summary = "Get one delivery note", description = "By its number (DN-2026-000001) or id. 404 NOT_FOUND.")
    public DeliveryNoteView get(@PathVariable String noteNo) {
        return notes.get(noteNo);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TRANSPORT, action = Action.CREATE)
    @Operation(summary = "Create a delivery note", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public DeliveryNoteResponse create(@Validated(OnCreate.class) @RequestBody DeliveryNoteRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.TRANSPORT, action = Action.UPDATE)
    @Operation(summary = "Update a delivery note", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public DeliveryNoteResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody DeliveryNoteRequest request) {
        return service.update(id, request);
    }
}
