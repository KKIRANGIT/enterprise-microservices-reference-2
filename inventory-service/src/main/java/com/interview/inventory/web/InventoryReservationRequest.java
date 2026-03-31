package com.interview.inventory.web;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record InventoryReservationRequest(
        @NotBlank String sku,
        @Min(1) int quantity
) {
}
