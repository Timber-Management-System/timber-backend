package lk.timbertrack.core.web;

import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import java.util.Set;
import org.springframework.data.domain.Sort;

/**
 * Paging query parameters: page (1-based, default 1), pageSize (default 20, max 100), sort ("field,asc" or
 * "field,desc", default newest first) and q (search text).
 */
public record PageQuery(Integer page, Integer pageSize, String sort, String q) {

    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;
    /** Query parameter names that are not filters. */
    public static final Set<String> RESERVED = Set.of("page", "pageSize", "sort", "q");

    public static PageQuery defaults() {
        return new PageQuery(1, DEFAULT_SIZE, null, null);
    }

    public int pageNumber() {
        return page == null || page < 1 ? 1 : page;
    }

    public int pageIndex() {
        return pageNumber() - 1;
    }

    public int size() {
        if (pageSize == null || pageSize < 1) {
            return DEFAULT_SIZE;
        }
        return Math.min(pageSize, MAX_SIZE);
    }

    /** Turns "field,dir" into a Sort. Only fields in {@code allowed} can be used. */
    public Sort toSort(Set<String> allowed) {
        if (sort == null || sort.isBlank()) {
            return Sort.by(Sort.Direction.DESC, "id");
        }
        String[] parts = sort.split(",");
        String field = parts[0].trim();
        if (!allowed.contains(field)) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Cannot sort by '" + field + "'");
        }
        boolean desc = parts.length > 1 && "desc".equalsIgnoreCase(parts[1].trim());
        return Sort.by(desc ? Sort.Direction.DESC : Sort.Direction.ASC, field).and(Sort.by(Sort.Direction.DESC, "id"));
    }
}
