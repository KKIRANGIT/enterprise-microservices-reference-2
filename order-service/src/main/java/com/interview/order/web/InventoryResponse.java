package com.interview.order.web;

public record InventoryResponse(
        String sku,
        int availableQuantity
) {
}
