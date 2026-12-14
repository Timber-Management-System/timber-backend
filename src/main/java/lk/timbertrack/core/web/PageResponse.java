package lk.timbertrack.core.web;

import java.util.List;

/** Paged list body: {"items": [...], "page": 1, "pageSize": 20, "totalItems": 135}. page is 1-based. */
public record PageResponse<T>(List<T> items, int page, int pageSize, long totalItems) {
}
