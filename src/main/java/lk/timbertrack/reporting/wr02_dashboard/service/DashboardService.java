package lk.timbertrack.reporting.wr02_dashboard.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * WR-02 Dashboards (WR-02): endpoints that are not plain create / read / update.
 * Each method is a TODO for the WR-02 developer. Read README.md in this folder first.
 */
@Service
public class DashboardService {

    /**
     * GET /dashboard
     * KPI cards for the signed-in user's role: permits expiring, quota used, trips in transit, stock m3, overdue invoices.
     * TODO(WR-02): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode dashboard(Map<String, String> params) {
        throw new NotImplementedYetException("WR-02", "GET /dashboard");
    }
}
