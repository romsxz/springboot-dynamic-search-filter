package com.example.dynamicsearch.specification;

import com.example.dynamicsearch.dto.FilterCriteria;
import com.example.dynamicsearch.enums.FilterOperation;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Fluent builder for composing multiple GenericSpecification instances
 * into a single Specification using AND or OR logical operators.
 *
 * Usage:
 * <pre>
 *   Specification&lt;Product&gt; spec = new SpecificationBuilder&lt;Product&gt;()
 *       .with("category", FilterOperation.EQ, "Electronics")
 *       .with("price", FilterOperation.LTE, 1000)
 *       .withLogicalOperator("AND")
 *       .build();
 *
 *   productRepository.findAll(spec, pageable);
 * </pre>
 */
public class SpecificationBuilder<T> {

    private final List<FilterCriteria> criteriaList = new ArrayList<>();
    private String logicalOperator = "AND";

    public SpecificationBuilder<T> with(FilterCriteria criteria) {
        criteriaList.add(criteria);
        return this;
    }

    public SpecificationBuilder<T> with(String field, FilterOperation operation, Object value) {
        criteriaList.add(FilterCriteria.builder()
                .field(field)
                .operation(operation)
                .value(value)
                .build());
        return this;
    }

    public SpecificationBuilder<T> withLogicalOperator(String logicalOperator) {
        this.logicalOperator = logicalOperator != null ? logicalOperator : "AND";
        return this;
    }

    public Specification<T> build() {
        if (criteriaList.isEmpty()) {
            return Specification.where(null);
        }

        Specification<T> result = new GenericSpecification<>(criteriaList.get(0));
        for (int i = 1; i < criteriaList.size(); i++) {
            GenericSpecification<T> next = new GenericSpecification<>(criteriaList.get(i));
            result = "OR".equalsIgnoreCase(logicalOperator)
                    ? Specification.where(result).or(next)
                    : Specification.where(result).and(next);
        }
        return result;
    }
}
