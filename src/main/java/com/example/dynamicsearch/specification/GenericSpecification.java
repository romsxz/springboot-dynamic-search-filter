package com.example.dynamicsearch.specification;

import com.example.dynamicsearch.dto.FilterCriteria;
import jakarta.persistence.criteria.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Generic, reusable JPA Specification implementation.
 *
 * Industry-standard approach: implements Specification<T> so it can be used
 * with any JPA entity that has a JpaSpecificationExecutor repository.
 *
 * Type-safe dynamic predicate building:
 *  - Resolves the entity field's Java type at runtime
 *  - Converts filter values to the correct type before comparison
 *  - Supports nested field access via dot notation (e.g., "address.city")
 */
@RequiredArgsConstructor
public class GenericSpecification<T> implements Specification<T> {

    private final FilterCriteria criteria;

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public Predicate toPredicate(Root<T> root, CriteriaQuery<?> query, CriteriaBuilder cb) {
        Path<?> path = resolvePath(root, criteria.getField());
        Class<?> fieldType = path.getJavaType();

        return switch (criteria.getOperation()) {
            case EQ -> cb.equal(path, convertValue(criteria.getValue(), fieldType));
            case NE -> cb.notEqual(path, convertValue(criteria.getValue(), fieldType));
            case LIKE -> cb.like(
                    cb.lower((Path<String>) path),
                    "%" + criteria.getValue().toString().toLowerCase() + "%"
            );
            case STARTS_WITH -> cb.like(
                    cb.lower((Path<String>) path),
                    criteria.getValue().toString().toLowerCase() + "%"
            );
            case ENDS_WITH -> cb.like(
                    cb.lower((Path<String>) path),
                    "%" + criteria.getValue().toString().toLowerCase()
            );
            case GT -> cb.greaterThan(
                    (Path<Comparable>) path,
                    (Comparable) convertValue(criteria.getValue(), fieldType)
            );
            case GTE -> cb.greaterThanOrEqualTo(
                    (Path<Comparable>) path,
                    (Comparable) convertValue(criteria.getValue(), fieldType)
            );
            case LT -> cb.lessThan(
                    (Path<Comparable>) path,
                    (Comparable) convertValue(criteria.getValue(), fieldType)
            );
            case LTE -> cb.lessThanOrEqualTo(
                    (Path<Comparable>) path,
                    (Comparable) convertValue(criteria.getValue(), fieldType)
            );
            case BETWEEN -> cb.between(
                    (Path<Comparable>) path,
                    (Comparable) convertValue(criteria.getValue(), fieldType),
                    (Comparable) convertValue(criteria.getValueTo(), fieldType)
            );
            case IN -> {
                List<Object> convertedValues = criteria.getValues().stream()
                        .map(v -> convertValue(v, fieldType))
                        .collect(Collectors.toList());
                yield path.in(convertedValues);
            }
            case IS_NULL -> cb.isNull(path);
            case IS_NOT_NULL -> cb.isNotNull(path);
        };
    }

    /**
     * Resolves a potentially nested field path.
     * Example: "address.city" -> root.get("address").get("city")
     */
    private Path<?> resolvePath(Root<T> root, String field) {
        String[] parts = field.split("\\.");
        Path<?> path = root.get(parts[0]);
        for (int i = 1; i < parts.length; i++) {
            path = path.get(parts[i]);
        }
        return path;
    }

    /**
     * Converts a filter value (often a String or Number from JSON deserialization)
     * to the target entity field type. This handles Jackson's default numeric type
     * mappings (Integer for whole numbers, Double for decimals) against entity
     * field types like BigDecimal, Long, Enum, etc.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private Object convertValue(Object value, Class<?> targetType) {
        if (value == null) return null;
        if (targetType.isInstance(value)) return value;

        String str = value.toString();
        if (targetType == BigDecimal.class) return new BigDecimal(str);
        if (targetType == Integer.class || targetType == int.class) return Integer.valueOf(str);
        if (targetType == Long.class || targetType == long.class) return Long.valueOf(str);
        if (targetType == Double.class || targetType == double.class) return Double.valueOf(str);
        if (targetType == Boolean.class || targetType == boolean.class) return Boolean.valueOf(str);
        if (targetType.isEnum()) return Enum.valueOf((Class<Enum>) targetType, str.toUpperCase());
        if (targetType == LocalDateTime.class) return LocalDateTime.parse(str);
        if (targetType == LocalDate.class) return LocalDate.parse(str);
        return value;
    }
}
