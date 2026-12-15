package lk.timbertrack.admin.fr56_notifications.api.dto;

import com.fasterxml.jackson.databind.JsonNode;

/** POST /notifications/read: ids is a list of notification ids, or the text "all". */
public record MarkReadRequest(JsonNode ids) {
}
