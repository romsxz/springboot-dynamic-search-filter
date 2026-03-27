package com.example.dynamicsearch.controller;

import com.example.dynamicsearch.dto.*;
import com.example.dynamicsearch.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@Tag(name = "Products", description = "Product management and dynamic search APIs")
public class ProductController {

    private final ProductService productService;

    @GetMapping
    @Operation(
        summary = "Get all products",
        description = "Retrieve all products with optional pagination and sorting"
    )
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Products retrieved successfully")
    })
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> getAllProducts(
            @Parameter(description = "Page number (0-based)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size", example = "10")
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Field to sort by", example = "price")
            @RequestParam(defaultValue = "id") String sortBy,
            @Parameter(description = "Sort direction: ASC or DESC", example = "ASC")
            @RequestParam(defaultValue = "ASC") String sortDirection) {
        return ResponseEntity.ok(productService.getAllProducts(page, size, sortBy, sortDirection));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product by ID", description = "Retrieve a specific product by its unique identifier")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Product found"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Product not found", content = @Content)
    })
    public ResponseEntity<ApiResponse<ProductResponse>> getProductById(
            @Parameter(description = "Product ID", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }

    @PostMapping
    @Operation(summary = "Create a new product", description = "Create a new product entry in the catalog")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Product created successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation error", content = @Content)
    })
    public ResponseEntity<ApiResponse<ProductResponse>> createProduct(
            @Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productService.createProduct(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a product", description = "Update all fields of an existing product")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Product updated successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Product not found", content = @Content),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation error", content = @Content)
    })
    public ResponseEntity<ApiResponse<ProductResponse>> updateProduct(
            @Parameter(description = "Product ID", example = "1") @PathVariable Long id,
            @Valid @RequestBody ProductRequest request) {
        return ResponseEntity.ok(productService.updateProduct(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a product", description = "Permanently delete a product from the catalog")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Product deleted successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Product not found", content = @Content)
    })
    public ResponseEntity<ApiResponse<Void>> deleteProduct(
            @Parameter(description = "Product ID", example = "1") @PathVariable Long id) {
        return ResponseEntity.ok(productService.deleteProduct(id));
    }

    @PostMapping("/search")
    @Operation(
        summary = "Dynamic search products",
        description = """
            Perform a flexible, dynamic product search using filter criteria.
            Filters are combined with AND (all must match) or OR (any must match) logic.
            
            **Field names available for filtering:**
            `id`, `name`, `category`, `brand`, `price`, `quantity`, `status`, `description`, `createdAt`, `updatedAt`
            
            **Example: Find active Apple products under $1500**
            ```json
            {
              "filters": [
                { "field": "brand",  "operation": "EQ",  "value": "Apple" },
                { "field": "status", "operation": "EQ",  "value": "ACTIVE" },
                { "field": "price",  "operation": "LTE", "value": 1500 }
              ],
              "logicalOperator": "AND",
              "sortBy": "price",
              "sortDirection": "ASC",
              "page": 0,
              "size": 10
            }
            ```
            """
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        content = @Content(
            mediaType = "application/json",
            examples = {
                @ExampleObject(name = "Filter by category (LIKE)", value = """
                    {
                      "filters": [
                        { "field": "category", "operation": "EQ", "value": "Electronics" }
                      ],
                      "sortBy": "price", "sortDirection": "ASC", "page": 0, "size": 10
                    }
                    """),
                @ExampleObject(name = "Price range (BETWEEN)", value = """
                    {
                      "filters": [
                        { "field": "price", "operation": "BETWEEN", "value": 200, "valueTo": 1000 }
                      ],
                      "sortBy": "price", "sortDirection": "ASC", "page": 0, "size": 10
                    }
                    """),
                @ExampleObject(name = "Multiple statuses (IN)", value = """
                    {
                      "filters": [
                        { "field": "status", "operation": "IN", "values": ["ACTIVE", "INACTIVE"] }
                      ],
                      "page": 0, "size": 10
                    }
                    """),
                @ExampleObject(name = "Name search (LIKE) + active status", value = """
                    {
                      "filters": [
                        { "field": "name",   "operation": "LIKE", "value": "pro" },
                        { "field": "status", "operation": "EQ",   "value": "ACTIVE" }
                      ],
                      "logicalOperator": "AND",
                      "sortBy": "name", "sortDirection": "ASC", "page": 0, "size": 10
                    }
                    """),
                @ExampleObject(name = "OR: Apple or Sony brand", value = """
                    {
                      "filters": [
                        { "field": "brand", "operation": "EQ", "value": "Apple" },
                        { "field": "brand", "operation": "EQ", "value": "Sony" }
                      ],
                      "logicalOperator": "OR",
                      "sortBy": "price", "sortDirection": "ASC", "page": 0, "size": 10
                    }
                    """)
            }
        )
    )
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Search completed successfully")
    })
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> searchProducts(
            @RequestBody SearchRequest searchRequest) {
        return ResponseEntity.ok(productService.searchProducts(searchRequest));
    }
}
