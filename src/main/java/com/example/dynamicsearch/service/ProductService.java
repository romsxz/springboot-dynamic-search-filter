package com.example.dynamicsearch.service;

import com.example.dynamicsearch.dto.*;

public interface ProductService {

    ApiResponse<PageResponse<ProductResponse>> getAllProducts(int page, int size, String sortBy, String sortDirection);

    ApiResponse<ProductResponse> getProductById(Long id);

    ApiResponse<ProductResponse> createProduct(ProductRequest request);

    ApiResponse<ProductResponse> updateProduct(Long id, ProductRequest request);

    ApiResponse<Void> deleteProduct(Long id);

    ApiResponse<PageResponse<ProductResponse>> searchProducts(SearchRequest searchRequest);
}
