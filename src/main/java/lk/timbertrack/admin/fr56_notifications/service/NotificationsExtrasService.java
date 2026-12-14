package lk.timbertrack.admin.fr56_notifications.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-56 Notifications: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-56 developer. Read README.md in this folder first.
 */
@Service
public class NotificationsExtrasService {

    /**
     * POST /notifications/read-all
     * Mark all of the current user's notifications as read.
     * TODO(FR-56): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode readAll(JsonNode body) {
        throw new NotImplementedYetException("FR-56", "POST /notifications/read-all");
    }

    /**
     * GET /notifications/unread-count
     * Number of unread notifications for the bell icon.
     * TODO(FR-56): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode unreadCount(Map<String, String> params) {
        throw new NotImplementedYetException("FR-56", "GET /notifications/unread-count");
    }
}
