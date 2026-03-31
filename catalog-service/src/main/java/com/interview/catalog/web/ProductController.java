package com.interview.catalog.web;

import com.interview.catalog.service.ProductService;
import com.interview.platform.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/catalog")
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @PostMapping("/products")
    public ApiResponse<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        return ApiResponse.ok("Product created", service.create(request));
    }

    @GetMapping("/products/{sku}")
    public ApiResponse<ProductResponse> bySku(@PathVariable String sku) {
        return ApiResponse.ok("Product fetched", service.getBySku(sku));
    }
}
