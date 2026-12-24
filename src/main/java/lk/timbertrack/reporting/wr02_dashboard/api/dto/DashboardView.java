package lk.timbertrack.reporting.wr02_dashboard.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/** The dashboard page's shape: KPI tiles and widgets. Labels are the English texts the frontend translates. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record DashboardView(String screen, String title, List<Kpi> kpis, List<Widget> widgets) {

    public record Kpi(String label, String value, String hint, String tone, String href) {
    }

    /** type "table" (columns, rows) or "list" (items); unused parts are left out. */
    public record Widget(String type, String title, String span, List<String> columns, List<List<String>> rows,
            List<Item> items, String viewAllHref) {
    }

    public record Item(String text, String meta, String tone) {
    }
}
