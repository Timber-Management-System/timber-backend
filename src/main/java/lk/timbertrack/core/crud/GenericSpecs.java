package lk.timbertrack.core.crud;

import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/** Small Specification helpers used by CrudService for filters and search. */
public final class GenericSpecs {

    private GenericSpecs() {
    }

    /** AND of all parts (an empty list matches everything). */
    public static <E> Specification<E> all(List<Specification<E>> parts) {
        return (root, query, cb) -> cb.and(parts.stream()
                .map(s -> s.toPredicate(root, query, cb))
                .filter(Objects::nonNull)
                .toArray(Predicate[]::new));
    }

    /** field = value, with the text value converted to the field's Java type. */
    public static <E> Specification<E> equalTo(String field, String raw) {
        return (root, query, cb) -> {
            Path<Object> path = root.get(field);
            return cb.equal(path, convert(raw, path.getJavaType(), field));
        };
    }

    /** Case-insensitive "contains" over several text fields (OR). */
    public static <E> Specification<E> search(Set<String> fields, String text) {
        String escaped = text.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        String like = "%" + escaped + "%";
        return (root, query, cb) -> cb.or(fields.stream()
                .map(f -> cb.like(cb.lower(root.<String>get(f)), like, '\\'))
                .toArray(Predicate[]::new));
    }

    static Object convert(String raw, Class<?> type, String field) {
        try {
            if (type == String.class) {
                return raw;
            }
            if (type == Long.class) {
                return Long.valueOf(raw);
            }
            if (type == Integer.class) {
                return Integer.valueOf(raw);
            }
            if (type == Short.class) {
                return Short.valueOf(raw);
            }
            if (type == Boolean.class) {
                return Boolean.valueOf(raw);
            }
            if (type == BigDecimal.class) {
                return new BigDecimal(raw);
            }
            if (type == LocalDate.class) {
                return LocalDate.parse(raw);
            }
            if (type == UUID.class) {
                return UUID.fromString(raw);
            }
        } catch (RuntimeException ex) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Filter '" + field + "' has an invalid value");
        }
        throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Cannot filter by '" + field + "'");
    }
}
