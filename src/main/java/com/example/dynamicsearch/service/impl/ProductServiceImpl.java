package com.example.dynamicsearch.service.impl;

import com.example.dynamicsearch.dto.*;
import com.example.dynamicsearch.entity.Product;
import com.example.dynamicsearch.exception.ResourceNotFoundException;
import com.example.dynamicsearch.repository.ProductRepository;
import com.example.dynamicsearch.service.ProductService;
import com.example.dynamicsearch.specification.SpecificationBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;

    @Override
    @Transactional(readOnly = true)
    public ApiResponse<PageResponse<ProductResponse>> getAllProducts(
            int page, int size, String sortBy, String sortDirection) {
        log.info("Fetching all products - page={}, size={}, sortBy={}, dir={}", page, size, sortBy, sortDirection);

        Sort sort = buildSort(sortBy, sortDirection);
        Page<Product> productPage = productRepository.findAll(PageRequest.of(page, size, sort));
        return ApiResponse.success("Products retrieved successfully",
                PageResponse.from(productPage, this::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public ApiResponse<ProductResponse> getProductById(Long id) {
        log.info("Fetching product by id={}", id);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
        return ApiResponse.success("Product retrieved successfully", toResponse(product));
    }

    @Override
    public ApiResponse<ProductResponse> createProduct(ProductRequest request) {
        log.info("Creating product: name={}", request.getName());
        Product saved = productRepository.save(toEntity(request));
        return ApiResponse.success("Product created successfully", toResponse(saved));
    }

    @Override
    public ApiResponse<ProductResponse> updateProduct(Long id, ProductRequest request) {
        log.info("Updating product id={}", id);
        Product existing = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
        applyUpdate(existing, request);
        return ApiResponse.success("Product updated successfully", toResponse(productRepository.save(existing)));
    }

    @Override
    public ApiResponse<Void> deleteProduct(Long id) {
        log.info("Deleting product id={}", id);
        if (!productRepository.existsById(id)) {
            throw new ResourceNotFoundException("Product", "id", id);
        }
        productRepository.deleteById(id);
        return ApiResponse.success("Product deleted successfully", null);
    }

    @Override
    @Transactional(readOnly = true)
    public ApiResponse<PageResponse<ProductResponse>> searchProducts(SearchRequest request) {
        log.info("Searching products with {} filter(s), operator={}", request.getFilters().size(), request.getLogicalOperator());

        SpecificationBuilder<Product> builder = new SpecificationBuilder<Product>()
                .withLogicalOperator(request.getLogicalOperator());

        if (request.getFilters() != null) {
            request.getFilters().forEach(builder::with);
        }

        Specification<Product> spec = builder.build();
        Sort sort = buildSort(request.getSortBy(), request.getSortDirection());
        Page<Product> page = productRepository.findAll(spec, PageRequest.of(request.getPage(), request.getSize(), sort));

        return ApiResponse.success(
                String.format("Found %d product(s) matching your criteria", page.getTotalElements()),
                PageResponse.from(page, this::toResponse));
    }

    // ── Mapping helpers ──────────────────────────────────────────────────────

    private ProductResponse toResponse(Product p) {
        return ProductResponse.builder()
                .id(p.getId())
                .name(p.getName())
                .category(p.getCategory())
                .brand(p.getBrand())
                .price(p.getPrice())
                .quantity(p.getQuantity())
                .status(p.getStatus())
                .description(p.getDescription())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }

    private Product toEntity(ProductRequest r) {
        return Product.builder()
                .name(r.getName())
                .category(r.getCategory())
                .brand(r.getBrand())
                .price(r.getPrice())
                .quantity(r.getQuantity())
                .status(r.getStatus())
                .description(r.getDescription())
                .build();
    }

    private void applyUpdate(Product product, ProductRequest r) {
        product.setName(r.getName());
        product.setCategory(r.getCategory());
        product.setBrand(r.getBrand());
        product.setPrice(r.getPrice());
        product.setQuantity(r.getQuantity());
        product.setStatus(r.getStatus());
        product.setDescription(r.getDescription());
    }

    private Sort buildSort(String sortBy, String sortDirection) {
        return "DESC".equalsIgnoreCase(sortDirection)
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
    }
}
