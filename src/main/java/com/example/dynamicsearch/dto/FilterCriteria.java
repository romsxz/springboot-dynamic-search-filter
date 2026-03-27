package com.example.dynamicsearch.dto;

import com.example.dynamicsearch.enums.FilterOperation;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "A single filter criterion defining a field, operation, and value(s) to filter by")
public class FilterCriteria {

    @Schema(
        description = "Entity field name to apply the filter on. Supports nested fields using dot notation (e.g., 'category.name')",
        example = "name",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    private String field;

    @Schema(
        description = "Filter operation to apply",
        example = "LIKE",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    private FilterOperation operation;

    @Schema(
        description = "Primary comparison value. Used for EQ, NE, LIKE, STARTS_WITH, ENDS_WITH, GT, GTE, LT, LTE, BETWEEN",
        example = "iPhone"
    )
    private Object value;

    @Schema(
        description = "Upper bound value for BETWEEN operation",
        example = "1000.00"
    )
    private Object valueTo;

    @Schema(
        description = "List of values for IN operation",
        example = "[\"ACTIVE\", \"INACTIVE\"]"
    )
    private List<Object> values;
}
