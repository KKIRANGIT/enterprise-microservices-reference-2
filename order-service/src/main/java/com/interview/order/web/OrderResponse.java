package com.interview.order.web;

import java.math.BigDecimal;
import java.util.List;

public record OrderResponse(
        Long orderId,
        String customerEmail,
        String status,
        BigDecimal totalAmount,
        List<OrderItemResponse> items
) {
    public record OrderItemResponse(
            String sku,
            int quantity,
            BigDecimal unitPrice
    ) {
    }
}
