package com.example.dynamicsearch.repository;

import com.example.dynamicsearch.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

/**
 * Product repository extending JpaSpecificationExecutor to enable dynamic
 * query filtering via JPA Specifications (Criteria API).
 *
 * Key interfaces:
 *   - JpaRepository: standard CRUD + pagination operations
 *   - JpaSpecificationExecutor: findAll(Specification, Pageable) for dynamic filtering
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
}
