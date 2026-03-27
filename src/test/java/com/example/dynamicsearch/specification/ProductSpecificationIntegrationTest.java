package com.example.dynamicsearch.specification;

import com.example.dynamicsearch.dto.FilterCriteria;
import com.example.dynamicsearch.entity.Product;
import com.example.dynamicsearch.enums.FilterOperation;
import com.example.dynamicsearch.enums.ProductStatus;
import com.example.dynamicsearch.repository.ProductRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for GenericSpecification and SpecificationBuilder
 * using an in-memory H2 database via @DataJpaTest.
 * Verifies that all FilterOperation types produce the correct SQL predicates.
 */
@DataJpaTest
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=never"
})
@DisplayName("GenericSpecification Integration Tests")
class ProductSpecificationIntegrationTest {

    @Autowired
    private ProductRepository productRepository;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();

        productRepository.saveAll(List.of(
                product("iPhone 15 Pro",       "Electronics", "Apple",    new BigDecimal("999.99"),  50,  ProductStatus.ACTIVE),
                product("Samsung Galaxy S24",   "Electronics", "Samsung",  new BigDecimal("899.99"),  30,  ProductStatus.ACTIVE),
                product("MacBook Pro M3",       "Computers",   "Apple",    new BigDecimal("1999.99"), 20,  ProductStatus.ACTIVE),
                product("Discontinued Widget",  "Electronics", "Unknown",  new BigDecimal("49.99"),   0,   ProductStatus.DISCONTINUED),
                product("Sony Headphones",      "Audio",       "Sony",     new BigDecimal("349.99"),  100, ProductStatus.INACTIVE)
        ));
    }

    private Product product(String name, String category, String brand,
                             BigDecimal price, int qty, ProductStatus status) {
        return Product.builder()
                .name(name).category(category).brand(brand)
                .price(price).quantity(qty).status(status)
                .description("Test product: " + name)
                .build();
    }

    // ── EQ ───────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("EQ operation")
    class EqTests {

        @Test
        @DisplayName("filters by exact category match")
        void filtersByCategory() {
            Specification<Product> spec = spec("category", FilterOperation.EQ, "Electronics");
            List<Product> result = productRepository.findAll(spec);
            assertThat(result).hasSize(3)
                    .allMatch(p -> "Electronics".equals(p.getCategory()));
        }

        @Test
        @DisplayName("filters by enum status")
        void filtersByStatus() {
            Specification<Product> spec = spec("status", FilterOperation.EQ, "ACTIVE");
            List<Product> result = productRepository.findAll(spec);
            assertThat(result).hasSize(3)
                    .allMatch(p -> ProductStatus.ACTIVE.equals(p.getStatus()));
        }

        @Test
        @DisplayName("returns empty list when no match")
        void returnsEmptyWhenNoMatch() {
            Specification<Product> spec = spec("brand", FilterOperation.EQ, "NonExistentBrand");
            assertThat(productRepository.findAll(spec)).isEmpty();
        }
    }

    // ── NE ───────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("NE operation")
    class NeTests {

        @Test
        @DisplayName("excludes products matching the value")
        void excludesMatchingProducts() {
            Specification<Product> spec = spec("category", FilterOperation.NE, "Electronics");
            List<Product> result = productRepository.findAll(spec);
            assertThat(result).hasSize(2)
                    .noneMatch(p -> "Electronics".equals(p.getCategory()));
        }
    }

    // ── LIKE / STARTS_WITH / ENDS_WITH ────────────────────────────────────────

    @Nested
    @DisplayName("String pattern operations")
    class StringPatternTests {

        @Test
        @DisplayName("LIKE: case-insensitive contains")
        void likeIsCaseInsensitive() {
            Specification<Product> spec = spec("name", FilterOperation.LIKE, "pro");
            List<Product> result = productRepository.findAll(spec);
            assertThat(result).hasSize(2)
                    .allMatch(p -> p.getName().toLowerCase().contains("pro"));
        }

        @Test
        @DisplayName("STARTS_WITH: matches brand starting with 'Apple'")
        void startsWithApple() {
            Specification<Product> spec = spec("brand", FilterOperation.STARTS_WITH, "apple");
            List<Product> result = productRepository.findAll(spec);
            assertThat(result).hasSize(2)
                    .allMatch(p -> "Apple".equals(p.getBrand()));
        }

        @Test
        @DisplayName("ENDS_WITH: matches names ending with 'Pro'")
        void endsWithPro() {
            Specification<Product> spec = spec("name", FilterOperation.ENDS_WITH, "pro");
            List<Product> result = productRepository.findAll(spec);
            assertThat(result).isNotEmpty()
                    .allMatch(p -> p.getName().toLowerCase().endsWith("pro"));
        }
    }

    // ── Numeric comparisons ───────────────────────────────────────────────────

    @Nested
    @DisplayName("Numeric comparison operations")
    class NumericComparisonTests {

        @Test
        @DisplayName("GT: price greater than 900")
        void priceGreaterThan900() {
            Specification<Product> spec = spec("price", FilterOperation.GT, 900);
            List<Product> result = productRepository.findAll(spec);
            assertThat(result).hasSize(2)
                    .allMatch(p -> p.getPrice().compareTo(new BigDecimal("900")) > 0);
        }

        @Test
        @DisplayName("GTE: price greater than or equal to 899.99")
        void priceGte() {
            Specification<Product> spec = spec("price", FilterOperation.GTE, "899.99");
            List<Product> result = productRepository.findAll(spec);
            assertThat(result).hasSize(3)
                    .allMatch(p -> p.getPrice().compareTo(new BigDecimal("899.99")) >= 0);
        }

        @Test
        @DisplayName("LT: price less than 100")
        void priceLessThan100() {
            Specification<Product> spec = spec("price", FilterOperation.LT, 100);
            List<Product> result = productRepository.findAll(spec);
            assertThat(result).hasSize(1)
                    .allMatch(p -> p.getPrice().compareTo(new BigDecimal("100")) < 0);
        }

        @Test
        @DisplayName("LTE: quantity less than or equal to 30")
        void quantityLte30() {
            Specification<Product> spec = spec("quantity", FilterOperation.LTE, 30);
            List<Product> result = productRepository.findAll(spec);
            assertThat(result).hasSize(3)
                    .allMatch(p -> p.getQuantity() <= 30);
        }

        @Test
        @DisplayName("BETWEEN: price between 300 and 1000 (inclusive)")
        void priceBetween300And1000() {
            Specification<Product> spec = new GenericSpecification<>(
                    FilterCriteria.builder()
                            .field("price").operation(FilterOperation.BETWEEN)
                            .value(300).valueTo(1000).build()
            );
            List<Product> result = productRepository.findAll(spec);
            assertThat(result).hasSize(3)
                    .allMatch(p -> p.getPrice().compareTo(new BigDecimal("300")) >= 0
                            && p.getPrice().compareTo(new BigDecimal("1000")) <= 0);
        }
    }

    // ── IN ────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("IN operation")
    class InTests {

        @Test
        @DisplayName("IN: matches multiple statuses")
        void multipleStatuses() {
            Specification<Product> spec = inSpec("status", List.of("ACTIVE", "INACTIVE"));
            List<Product> result = productRepository.findAll(spec);
            assertThat(result).hasSize(4)
                    .allMatch(p -> ProductStatus.ACTIVE.equals(p.getStatus())
                            || ProductStatus.INACTIVE.equals(p.getStatus()));
        }

        @Test
        @DisplayName("IN: matches multiple brands")
        void multipleBrands() {
            Specification<Product> spec = inSpec("brand", List.of("Apple", "Sony"));
            List<Product> result = productRepository.findAll(spec);
            assertThat(result).hasSize(3);
        }
    }

    // ── IS_NULL / IS_NOT_NULL ─────────────────────────────────────────────────

    @Nested
    @DisplayName("NULL check operations")
    class NullTests {

        @Test
        @DisplayName("IS_NOT_NULL: description is not null for all seeded records")
        void descriptionIsNotNull() {
            Specification<Product> spec = spec("description", FilterOperation.IS_NOT_NULL, null);
            List<Product> result = productRepository.findAll(spec);
            assertThat(result).hasSize(5);
        }

        @Test
        @DisplayName("IS_NULL: returns empty for description (all have descriptions)")
        void noNullDescriptions() {
            Specification<Product> spec = spec("description", FilterOperation.IS_NULL, null);
            List<Product> result = productRepository.findAll(spec);
            assertThat(result).isEmpty();
        }
    }

    // ── SpecificationBuilder (combined filters) ───────────────────────────────

    @Nested
    @DisplayName("SpecificationBuilder combined filters")
    class SpecificationBuilderTests {

        @Test
        @DisplayName("AND: Apple brand + price > 500")
        void appleAndPriceGt500() {
            Specification<Product> spec = new SpecificationBuilder<Product>()
                    .with("brand", FilterOperation.EQ, "Apple")
                    .with("price", FilterOperation.GT, 500)
                    .withLogicalOperator("AND")
                    .build();

            List<Product> result = productRepository.findAll(spec);
            assertThat(result).hasSize(2)
                    .allMatch(p -> "Apple".equals(p.getBrand())
                            && p.getPrice().compareTo(new BigDecimal("500")) > 0);
        }

        @Test
        @DisplayName("OR: Apple brand OR Sony brand")
        void appleOrSony() {
            Specification<Product> spec = new SpecificationBuilder<Product>()
                    .with("brand", FilterOperation.EQ, "Apple")
                    .with("brand", FilterOperation.EQ, "Sony")
                    .withLogicalOperator("OR")
                    .build();

            List<Product> result = productRepository.findAll(spec);
            assertThat(result).hasSize(3);
        }

        @Test
        @DisplayName("returns all products when no criteria added")
        void returnsAllWithNoCriteria() {
            Specification<Product> spec = new SpecificationBuilder<Product>().build();
            List<Product> result = productRepository.findAll(spec);
            assertThat(result).hasSize(5);
        }

        @Test
        @DisplayName("three criteria: Electronics + ACTIVE + price < 1000")
        void threeCriteriaAnded() {
            Specification<Product> spec = new SpecificationBuilder<Product>()
                    .with("category", FilterOperation.EQ, "Electronics")
                    .with("status",   FilterOperation.EQ, "ACTIVE")
                    .with("price",    FilterOperation.LT, 1000)
                    .withLogicalOperator("AND")
                    .build();

            List<Product> result = productRepository.findAll(spec);
            assertThat(result).hasSize(2)
                    .allMatch(p -> "Electronics".equals(p.getCategory())
                            && ProductStatus.ACTIVE.equals(p.getStatus())
                            && p.getPrice().compareTo(new BigDecimal("1000")) < 0);
        }
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private Specification<Product> spec(String field, FilterOperation op, Object value) {
        return new GenericSpecification<>(
                FilterCriteria.builder().field(field).operation(op).value(value).build());
    }

    private Specification<Product> inSpec(String field, List<Object> values) {
        return new GenericSpecification<>(
                FilterCriteria.builder().field(field).operation(FilterOperation.IN).values(values).build());
    }
}
