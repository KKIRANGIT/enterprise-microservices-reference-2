package com.interview.order.web;

public record InventoryReservationRequest(
        String sku,
        int quantity
) {
}
