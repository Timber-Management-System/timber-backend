package lk.timbertrack.reporting.wr03_search.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lk.timbertrack.core.security.AppUserDetails;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.reporting.wr03_search.api.dto.SearchHit;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** WR-03: search by number or name, only in areas the user may read. Customer accounts find nothing. */
@Service
public class SearchService {

    /** Matches per kind of record. */
    private static final int LIMIT = 5;

    private record Source(String area, String type, String href, String sql) {
    }

    private static final List<Source> SOURCES = List.of(
            new Source("LICENCES_PERMITS", "PERMIT", "/licence-permit/felling-permit",
                    "SELECT id, permit_no, status FROM licence.felling_permits WHERE permit_no ILIKE ?"),
            new Source("TREES_FELLING", "TREE", "/site-tree/tree-survey",
                    "SELECT id, tag_no, status FROM site.trees WHERE tag_no ILIKE ?"),
            new Source("TREES_FELLING", "LOG", "/felling/log-tags",
                    "SELECT id, log_no, status FROM felling.logs WHERE log_no ILIKE ?"),
            new Source("TRANSPORT", "TRIP", "/transport/trips",
                    "SELECT id, trip_no, status FROM transport.trips WHERE trip_no ILIKE ?"),
            new Source("CUSTOMERS_SALES", "CUSTOMER", "/sales/customers",
                    "SELECT id, name, customer_code FROM sales.customers WHERE concat_ws(' ', name, customer_code) ILIKE ?"),
            new Source("CUSTOMERS_SALES", "ORDER", "/sales/quotations-orders",
                    "SELECT id, order_no, status FROM sales.sales_orders WHERE order_no ILIKE ?"),
            new Source("INVOICES_PAYMENTS", "INVOICE", "/sales/invoicing-payments",
                    "SELECT id, invoice_no, status FROM sales.invoices WHERE invoice_no ILIKE ?"));

    private final JdbcTemplate jdbc;

    public SearchService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<SearchHit> search(String q) {
        AppUserDetails user = CurrentUser.get().orElseThrow();
        List<SearchHit> hits = new ArrayList<>();
        if (user.getCustomerId() != null || q == null || q.trim().length() < 2) {
            return hits;
        }
        String like = "%" + q.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        Set<String> authorities = user.getAuthorities().stream().map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
        for (Source source : SOURCES) {
            if (authorities.contains("PERM_" + source.area() + "_READ")) {
                hits.addAll(jdbc.query(source.sql() + " ORDER BY id DESC LIMIT " + LIMIT,
                        (rs, i) -> new SearchHit(source.type(), rs.getString(1), rs.getString(2), rs.getString(3), source.href()), like));
            }
        }
        return hits;
    }
}
