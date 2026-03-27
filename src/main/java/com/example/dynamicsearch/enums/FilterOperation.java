package com.example.dynamicsearch.enums;

/**
 * Supported filter operations for dynamic query building.
 * Maps directly to JPA CriteriaBuilder predicates.
 */
public enum FilterOperation {
    EQ,           // Equals:                field = value
    NE,           // Not Equals:            field != value
    LIKE,         // Contains:              field LIKE '%value%' (case-insensitive)
    STARTS_WITH,  // Starts With:           field LIKE 'value%' (case-insensitive)
    ENDS_WITH,    // Ends With:             field LIKE '%value' (case-insensitive)
    GT,           // Greater Than:          field > value
    GTE,          // Greater Than or Equal: field >= value
    LT,           // Less Than:             field < value
    LTE,          // Less Than or Equal:    field <= value
    BETWEEN,      // Between (inclusive):   field BETWEEN value AND valueTo
    IN,           // In List:               field IN (values)
    IS_NULL,      // Is Null:               field IS NULL
    IS_NOT_NULL   // Is Not Null:           field IS NOT NULL
}
