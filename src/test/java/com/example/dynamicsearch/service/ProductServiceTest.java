package com.example.dynamicsearch.service;

import com.example.dynamicsearch.dto.*;
import com.example.dynamicsearch.entity.Product;
import com.example.dynamicsearch.enums.FilterOperation;
import com.example.dynamicsearch.enums.ProductStatus;
import com.example.dynamicsearch.exception.ResourceNotFoundException;
import com.example.dynamicsearch.repository.ProductRepository;
import com.example.dynamicsearch.service.impl.ProductServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductService Unit Tests")
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductServiceImpl productService;

    private Product sampleProduct;
    private ProductRequest sampleRequest;

    @BeforeEach
    void setUp() {
        sampleProduct = Product.builder()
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

    // ── getAllProducts ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getAllProducts")
    class GetAllProductsTests {

        @Test
        @DisplayName("returns paginated products when records exist")
        void returnsPagedProducts() {
            Page<Product> page = new PageImpl<>(List.of(sampleProduct), PageRequest.of(0, 10), 1);
            when(productRepository.findAll(any(Pageable.class))).thenReturn(page);

            ApiResponse<PageResponse<ProductResponse>> response =
                    productService.getAllProducts(0, 10, "id", "ASC");

            assertThat(response.isSuccess()).isTrue();
            assertThat(response.getData().getContent()).hasSize(1);
            assertThat(response.getData().getTotalElements()).isEqualTo(1L);
            assertThat(response.getData().getContent().get(0).getName()).isEqualTo("iPhone 15 Pro");
            verify(productRepository).findAll(any(Pageable.class));
        }

        @Test
        @DisplayName("returns empty page when no products exist")
        void returnsEmptyPage() {
            Page<Product> emptyPage = new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);
            when(productRepository.findAll(any(Pageable.class))).thenReturn(emptyPage);

            ApiResponse<PageResponse<ProductResponse>> response =
                    productService.getAllProducts(0, 10, "id", "ASC");

            assertThat(response.isSuccess()).isTrue();
            assertThat(response.getData().getContent()).isEmpty();
            assertThat(response.getData().getTotalElements()).isZero();
        }

        @Test
        @DisplayName("applies DESC sort when requested")
        void appliesDescSort() {
            Page<Product> page = new PageImpl<>(List.of(sampleProduct));
            when(productRepository.findAll(any(Pageable.class))).thenReturn(page);

            productService.getAllProducts(0, 10, "price", "DESC");

            verify(productRepository).findAll(argThat((Pageable p) ->
                    p.getSort().getOrderFor("price") != null &&
                    p.getSort().getOrderFor("price").isDescending()
            ));
        }
    }

    // ── getProductById ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getProductById")
    class GetProductByIdTests {

        @Test
        @DisplayName("returns product when found")
        void returnsProductWhenFound() {
            when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));

            ApiResponse<ProductResponse> response = productService.getProductById(1L);

            assertThat(response.isSuccess()).isTrue();
            assertThat(response.getData().getId()).isEqualTo(1L);
            assertThat(response.getData().getName()).isEqualTo("iPhone 15 Pro");
            assertThat(response.getData().getPrice()).isEqualByComparingTo(new BigDecimal("999.99"));
            assertThat(response.getData().getStatus()).isEqualTo(ProductStatus.ACTIVE);
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when product not found")
        void throwsWhenNotFound() {
            when(productRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> productService.getProductById(99L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Product")
                    .hasMessageContaining("99");
        }
    }

    // ── createProduct ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("createProduct")
    class CreateProductTests {

        @Test
        @DisplayName("saves and returns created product")
        void savesAndReturnsProduct() {
            when(productRepository.save(any(Product.class))).thenReturn(sampleProduct);

            ApiResponse<ProductResponse> response = productService.createProduct(sampleRequest);

            assertThat(response.isSuccess()).isTrue();
            assertThat(response.getMessage()).contains("created");
            assertThat(response.getData().getName()).isEqualTo("iPhone 15 Pro");
            assertThat(response.getData().getBrand()).isEqualTo("Apple");
            verify(productRepository).save(any(Product.class));
        }
    }

    // ── updateProduct ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("updateProduct")
    class UpdateProductTests {

        @Test
        @DisplayName("updates and returns product when found")
        void updatesProductSuccessfully() {
            ProductRequest updateRequest = ProductRequest.builder()
                    .name("iPhone 15 Pro Max")
                    .category("Electronics")
                    .brand("Apple")
                    .price(new BigDecimal("1199.99"))
                    .quantity(30)
                    .status(ProductStatus.ACTIVE)
                    .description("Updated")
                    .build();

            Product updatedProduct = Product.builder()
                    .id(1L).name("iPhone 15 Pro Max").category("Electronics")
                    .brand("Apple").price(new BigDecimal("1199.99")).quantity(30)
                    .status(ProductStatus.ACTIVE).description("Updated")
                    .createdAt(LocalDateTime.now()).updatedAt(LocalDateTime.now())
                    .build();

            when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));
            when(productRepository.save(any(Product.class))).thenReturn(updatedProduct);

            ApiResponse<ProductResponse> response = productService.updateProduct(1L, updateRequest);

            assertThat(response.isSuccess()).isTrue();
            assertThat(response.getData().getName()).isEqualTo("iPhone 15 Pro Max");
            assertThat(response.getData().getPrice()).isEqualByComparingTo(new BigDecimal("1199.99"));
        }

        @Test
        @DisplayName("throws ResourceNotFoundException for non-existent product")
        void throwsWhenProductNotFound() {
            when(productRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> productService.updateProduct(99L, sampleRequest))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    // ── deleteProduct ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("deleteProduct")
    class DeleteProductTests {

        @Test
        @DisplayName("deletes product successfully when it exists")
        void deletesSuccessfully() {
            when(productRepository.existsById(1L)).thenReturn(true);
            doNothing().when(productRepository).deleteById(1L);

            ApiResponse<Void> response = productService.deleteProduct(1L);

            assertThat(response.isSuccess()).isTrue();
            assertThat(response.getMessage()).contains("deleted");
            verify(productRepository).deleteById(1L);
        }

        @Test
        @DisplayName("throws ResourceNotFoundException and never calls deleteById")
        void throwsAndSkipsDeleteWhenNotFound() {
            when(productRepository.existsById(99L)).thenReturn(false);

            assertThatThrownBy(() -> productService.deleteProduct(99L))
                    .isInstanceOf(ResourceNotFoundException.class);

            verify(productRepository, never()).deleteById(any());
        }
    }

    // ── searchProducts ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("searchProducts")
    class SearchProductsTests {

        @Test
        @DisplayName("applies specification and returns matching products")
        void appliesSpecificationAndReturnsResults() {
            SearchRequest searchRequest = SearchRequest.builder()
                    .filters(List.of(
                            FilterCriteria.builder()
                                    .field("category")
                                    .operation(FilterOperation.EQ)
                                    .value("Electronics")
                                    .build()
                    ))
                    .sortBy("price").sortDirection("ASC").page(0).size(10)
                    .build();

            Page<Product> page = new PageImpl<>(List.of(sampleProduct), PageRequest.of(0, 10), 1);
            when(productRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

            ApiResponse<PageResponse<ProductResponse>> response = productService.searchProducts(searchRequest);

            assertThat(response.isSuccess()).isTrue();
            assertThat(response.getData().getContent()).hasSize(1);
            assertThat(response.getData().getTotalElements()).isEqualTo(1L);
            assertThat(response.getMessage()).contains("1");
            verify(productRepository).findAll(any(Specification.class), any(Pageable.class));
        }

        @Test
        @DisplayName("returns all products when no filters provided")
        void returnsAllProductsWithNoFilters() {
            SearchRequest searchRequest = SearchRequest.builder()
                    .filters(List.of()).page(0).size(10).build();

            Page<Product> page = new PageImpl<>(List.of(sampleProduct));
            when(productRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

            ApiResponse<PageResponse<ProductResponse>> response = productService.searchProducts(searchRequest);

            assertThat(response.isSuccess()).isTrue();
            assertThat(response.getData().getContent()).hasSize(1);
        }

        @Test
        @DisplayName("uses OR operator when specified")
        void usesOrOperatorWhenSpecified() {
            SearchRequest searchRequest = SearchRequest.builder()
                    .filters(List.of(
                            FilterCriteria.builder().field("brand").operation(FilterOperation.EQ).value("Apple").build(),
                            FilterCriteria.builder().field("brand").operation(FilterOperation.EQ).value("Sony").build()
                    ))
                    .logicalOperator("OR").page(0).size(10)
                    .build();

            Page<Product> page = new PageImpl<>(List.of(sampleProduct));
            when(productRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

            ApiResponse<PageResponse<ProductResponse>> response = productService.searchProducts(searchRequest);

            assertThat(response.isSuccess()).isTrue();
            verify(productRepository).findAll(any(Specification.class), any(Pageable.class));
        }
    }
}
