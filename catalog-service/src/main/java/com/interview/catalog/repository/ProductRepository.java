package com.interview.catalog.repository;

import com.interview.catalog.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findBySkuAndActiveTrue(String sku);
}
