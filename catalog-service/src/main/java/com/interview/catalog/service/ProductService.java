package com.interview.catalog.service;

import com.interview.catalog.domain.Product;
import com.interview.catalog.repository.ProductRepository;
import com.interview.catalog.web.ProductRequest;
import com.interview.catalog.web.ProductResponse;
import com.interview.platform.common.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product product = new Product();
        product.setSku(request.sku());
        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        return map(repository.save(product));
    }

    public ProductResponse getBySku(String sku) {
        return repository.findBySkuAndActiveTrue(sku)
                .map(this::map)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found for sku: " + sku));
    }

    private ProductResponse map(Product product) {
        return new ProductResponse(product.getId(), product.getSku(), product.getName(), product.getDescription(), product.getPrice(), product.isActive());
    }
}
