package com.interview.inventory.web;

public record InventoryResponse(
        String sku,
        int availableQuantity
) {
}
