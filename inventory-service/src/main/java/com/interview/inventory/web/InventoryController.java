package com.interview.inventory.web;

import com.interview.inventory.service.InventoryService;
import com.interview.platform.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    @GetMapping("/{sku}")
    public ApiResponse<InventoryResponse> get(@PathVariable String sku) {
        return ApiResponse.ok("Inventory fetched", service.getBySku(sku));
    }

    @PostMapping("/internal/reserve")
    public ApiResponse<InventoryResponse> reserve(@Valid @RequestBody InventoryReservationRequest request) {
        return ApiResponse.ok("Inventory reserved", service.reserve(request));
    }

    @PostMapping("/internal/release")
    public ApiResponse<InventoryResponse> release(@Valid @RequestBody InventoryReservationRequest request) {
        return ApiResponse.ok("Inventory released", service.release(request));
    }
}
