package com.example.dynamicsearch.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Dynamic search request containing filter criteria, logical operator, sorting, and pagination settings")
public class SearchRequest {

    @Schema(description = "List of filter criteria to apply to the query")
    @Builder.Default
    private List<FilterCriteria> filters = new ArrayList<>();

    @Schema(
        description = "Logical operator to combine multiple filter criteria: AND (all must match) or OR (any must match)",
        example = "AND",
        defaultValue = "AND",
        allowableValues = {"AND", "OR"}
    )
    @Builder.Default
    private String logicalOperator = "AND";

    @Schema(description = "Field name to sort results by", example = "price", defaultValue = "id")
    @Builder.Default
    private String sortBy = "id";

    @Schema(
        description = "Sort direction",
        example = "ASC",
        defaultValue = "ASC",
        allowableValues = {"ASC", "DESC"}
    )
    @Builder.Default
    private String sortDirection = "ASC";

    @Schema(description = "Zero-based page number", example = "0", defaultValue = "0")
    @Builder.Default
    private int page = 0;

    @Schema(description = "Number of records per page", example = "10", defaultValue = "10")
    @Builder.Default
    private int size = 10;
}
