package bytech.co.tz.invoice_system.common.pagination;

import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.Arrays;
import java.util.Locale;

// Building blocks for list filters. A filter whose value is null matches everything.
public final class Specs {
    private Specs() {
    }

    public static <T> Specification<T> notDeleted() {
        return (root, query, cb) -> cb.isNull(root.get("deletedAt"));
    }

    // equal(storeId, "store", "id") → store.id = :storeId
    public static <T> Specification<T> equal(Object value, String... path) {
        return (root, query, cb) -> {
            if (value == null) {
                return cb.conjunction();
            }
            Path<?> target = root;
            for (String attribute : path) {
                target = target.get(attribute);
            }
            return cb.equal(target, value);
        };
    }

    // Case-insensitive "contains" across any of the given string attributes.
    public static <T> Specification<T> search(String term, String... attributes) {
        return (root, query, cb) -> {
            if (term == null || term.isBlank()) {
                return cb.conjunction();
            }
            String pattern = "%" + escape(term.trim().toLowerCase(Locale.ROOT)) + "%";
            Predicate[] matches = Arrays.stream(attributes)
                    .map(attribute -> cb.like(cb.lower(root.<String>get(attribute)), pattern, '\\'))
                    .toArray(Predicate[]::new);
            return cb.or(matches);
        };
    }

    // Only applied when flag is true, e.g. ?activeOnly=true.
    public static <T> Specification<T> isTrueIf(boolean flag, String attribute) {
        return (root, query, cb) -> flag ? cb.isTrue(root.<Boolean>get(attribute)) : cb.conjunction();
    }

    private static String escape(String term) {
        return term.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
