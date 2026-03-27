package com.example.dynamicsearch.controller;

import com.example.dynamicsearch.dto.*;
import com.example.dynamicsearch.enums.FilterOperation;
import com.example.dynamicsearch.enums.ProductStatus;
import com.example.dynamicsearch.exception.GlobalExceptionHandler;
import com.example.dynamicsearch.exception.ResourceNotFoundException;
import com.example.dynamicsearch.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductController.class)
@Import(GlobalExceptionHandler.class)
@DisplayName("ProductController Unit Tests")
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductService productService;

    @Autowired
    private ObjectMapper objectMapper;

    private ProductResponse sampleResponse;
    private ProductRequest sampleRequest;

    @BeforeEach
    void setUp() {
        sampleResponse = ProductResponse.builder()
                .id(1L)
                .name("iPhone 15 Pro")
                .category("Electronics")
                .brand("Apple")
                .price(new BigDecimal("999.99"))
                .quantity(50)
                .status(ProductStatus.ACTIVE)
                .description("Apple flagship smartphone")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        sampleRequest = ProductRequest.builder()
                .name("iPhone 15 Pro")
                .category("Electronics")
                .brand("Apple")
                .price(new BigDecimal("999.99"))
                .quantity(50)
                .status(ProductStatus.ACTIVE)
                .description("Apple flagship smartphone")
                .build();
    }

    // ── GET /api/v1/products ─────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/v1/products")
    class GetAllProductsTests {

        @Test
        @DisplayName("200 - returns paginated products")
        void returns200WithPagedProducts() throws Exception {
            PageResponse<ProductResponse> pageResponse = PageResponse.<ProductResponse>builder()
                    .content(List.of(sampleResponse))
                    .pageNumber(0).pageSize(10).totalElements(1L).totalPages(1)
                    .last(true).first(true).build();

            when(productService.getAllProducts(anyInt(), anyInt(), anyString(), anyString()))
                    .thenReturn(ApiResponse.success("Products retrieved successfully", pageResponse));

            mockMvc.perform(get("/api/v1/products")
                            .param("page", "0").param("size", "10"))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.content[0].name").value("iPhone 15 Pro"))
                    .andExpect(jsonPath("$.data.totalElements").value(1))
                    .andExpect(jsonPath("$.data.pageNumber").value(0));
        }
    }

    // ── GET /api/v1/products/{id} ────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/v1/products/{id}")
    class GetProductByIdTests {

        @Test
        @DisplayName("200 - returns product when found")
        void returns200WhenFound() throws Exception {
            when(productService.getProductById(1L))
                    .thenReturn(ApiResponse.success("Product retrieved successfully", sampleResponse));

            mockMvc.perform(get("/api/v1/products/1"))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.id").value(1))
                    .andExpect(jsonPath("$.data.name").value("iPhone 15 Pro"))
                    .andExpect(jsonPath("$.data.brand").value("Apple"))
                    .andExpect(jsonPath("$.data.status").value("ACTIVE"));
        }

        @Test
        @DisplayName("404 - returns error when product not found")
        void returns404WhenNotFound() throws Exception {
            when(productService.getProductById(99L))
                    .thenThrow(new ResourceNotFoundException("Product", "id", 99L));

            mockMvc.perform(get("/api/v1/products/99"))
                    .andDo(print())
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Product")));
        }
    }

    // ── POST /api/v1/products ────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /api/v1/products")
    class CreateProductTests {

        @Test
        @DisplayName("201 - creates product with valid request")
        void returns201WhenCreated() throws Exception {
            when(productService.createProduct(any(ProductRequest.class)))
                    .thenReturn(ApiResponse.success("Product created successfully", sampleResponse));

            mockMvc.perform(post("/api/v1/products")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(sampleRequest)))
                    .andDo(print())
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.name").value("iPhone 15 Pro"))
                    .andExpect(jsonPath("$.data.category").value("Electronics"));
        }

        @Test
        @DisplayName("400 - returns validation error for blank name")
        void returns400ForBlankName() throws Exception {
            ProductRequest invalidRequest = ProductRequest.builder()
                    .name("")
                    .category("Electronics")
                    .price(new BigDecimal("999.99"))
                    .status(ProductStatus.ACTIVE)
                    .build();

            mockMvc.perform(post("/api/v1/products")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalidRequest)))
                    .andDo(print())
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false));
        }

        @Test
        @DisplayName("400 - returns validation error for missing price")
        void returns400ForMissingPrice() throws Exception {
            ProductRequest invalidRequest = ProductRequest.builder()
                    .name("Test Product")
                    .category("Electronics")
                    .status(ProductStatus.ACTIVE)
                    .build();

            mockMvc.perform(post("/api/v1/products")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalidRequest)))
                    .andDo(print())
                    .andExpect(status().isBadRequest());
        }
    }

    // ── PUT /api/v1/products/{id} ────────────────────────────────────────────

    @Nested
    @DisplayName("PUT /api/v1/products/{id}")
    class UpdateProductTests {

        @Test
        @DisplayName("200 - updates product successfully")
        void returns200WhenUpdated() throws Exception {
            when(productService.updateProduct(eq(1L), any(ProductRequest.class)))
                    .thenReturn(ApiResponse.success("Product updated successfully", sampleResponse));

            mockMvc.perform(put("/api/v1/products/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(sampleRequest)))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("Product updated successfully"));
        }

        @Test
        @DisplayName("404 - returns error when product not found")
        void returns404WhenNotFound() throws Exception {
            when(productService.updateProduct(eq(99L), any(ProductRequest.class)))
                    .thenThrow(new ResourceNotFoundException("Product", "id", 99L));

            mockMvc.perform(put("/api/v1/products/99")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(sampleRequest)))
                    .andDo(print())
                    .andExpect(status().isNotFound());
        }
    }

    // ── DELETE /api/v1/products/{id} ─────────────────────────────────────────

    @Nested
    @DisplayName("DELETE /api/v1/products/{id}")
    class DeleteProductTests {

        @Test
        @DisplayName("200 - deletes product successfully")
        void returns200WhenDeleted() throws Exception {
            when(productService.deleteProduct(1L))
                    .thenReturn(ApiResponse.success("Product deleted successfully", null));

            mockMvc.perform(delete("/api/v1/products/1"))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("Product deleted successfully"));
        }

        @Test
        @DisplayName("404 - returns error when product not found")
        void returns404WhenNotFound() throws Exception {
            when(productService.deleteProduct(99L))
                    .thenThrow(new ResourceNotFoundException("Product", "id", 99L));

            mockMvc.perform(delete("/api/v1/products/99"))
                    .andDo(print())
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.success").value(false));
        }
    }

    // ── POST /api/v1/products/search ─────────────────────────────────────────

    @Nested
    @DisplayName("POST /api/v1/products/search")
    class SearchProductsTests {

        @Test
        @DisplayName("200 - returns filtered results with EQ filter")
        void returns200WithFilteredResults() throws Exception {
            SearchRequest searchRequest = SearchRequest.builder()
                    .filters(List.of(FilterCriteria.builder()
                            .field("category").operation(FilterOperation.EQ).value("Electronics")
                            .build()))
                    .sortBy("price").sortDirection("ASC").page(0).size(10)
                    .build();

            PageResponse<ProductResponse> pageResponse = PageResponse.<ProductResponse>builder()
                    .content(List.of(sampleResponse))
                    .pageNumber(0).pageSize(10).totalElements(1L).totalPages(1)
                    .last(true).first(true).build();

            when(productService.searchProducts(any(SearchRequest.class)))
                    .thenReturn(ApiResponse.success("Found 1 product(s) matching your criteria", pageResponse));

            mockMvc.perform(post("/api/v1/products/search")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(searchRequest)))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.content[0].name").value("iPhone 15 Pro"))
                    .andExpect(jsonPath("$.data.totalElements").value(1));
        }

        @Test
        @DisplayName("200 - handles empty filter list (returns all)")
        void returns200WithEmptyFilters() throws Exception {
            SearchRequest searchRequest = SearchRequest.builder()
                    .filters(List.of()).page(0).size(10).build();

            PageResponse<ProductResponse> pageResponse = PageResponse.<ProductResponse>builder()
                    .content(List.of(sampleResponse))
                    .pageNumber(0).pageSize(10).totalElements(1L).totalPages(1)
                    .last(true).first(true).build();

            when(productService.searchProducts(any(SearchRequest.class)))
                    .thenReturn(ApiResponse.success("Found 1 product(s) matching your criteria", pageResponse));

            mockMvc.perform(post("/api/v1/products/search")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(searchRequest)))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true));
        }

        @Test
        @DisplayName("200 - handles BETWEEN filter")
        void returns200WithBetweenFilter() throws Exception {
            SearchRequest searchRequest = SearchRequest.builder()
                    .filters(List.of(FilterCriteria.builder()
                            .field("price").operation(FilterOperation.BETWEEN)
                            .value(100).valueTo(1000).build()))
                    .sortBy("price").sortDirection("ASC").page(0).size(10)
                    .build();

            PageResponse<ProductResponse> pageResponse = PageResponse.<ProductResponse>builder()
                    .content(List.of(sampleResponse))
                    .pageNumber(0).pageSize(10).totalElements(1L).totalPages(1)
                    .last(true).first(true).build();

            when(productService.searchProducts(any(SearchRequest.class)))
                    .thenReturn(ApiResponse.success("Found 1 product(s) matching your criteria", pageResponse));

            mockMvc.perform(post("/api/v1/products/search")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(searchRequest)))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true));
        }

        @Test
        @DisplayName("200 - handles IN filter with multiple values")
        void returns200WithInFilter() throws Exception {
            SearchRequest searchRequest = SearchRequest.builder()
                    .filters(List.of(FilterCriteria.builder()
                            .field("status").operation(FilterOperation.IN)
                            .values(List.of("ACTIVE", "INACTIVE")).build()))
                    .page(0).size(10).build();

            PageResponse<ProductResponse> pageResponse = PageResponse.<ProductResponse>builder()
                    .content(List.of(sampleResponse))
                    .pageNumber(0).pageSize(10).totalElements(1L).totalPages(1)
                    .last(true).first(true).build();

            when(productService.searchProducts(any(SearchRequest.class)))
                    .thenReturn(ApiResponse.success("Found 1 product(s) matching your criteria", pageResponse));

            mockMvc.perform(post("/api/v1/products/search")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(searchRequest)))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true));
        }
    }
}
