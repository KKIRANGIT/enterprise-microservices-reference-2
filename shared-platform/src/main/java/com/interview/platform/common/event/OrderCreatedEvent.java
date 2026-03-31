package com.interview.platform.common.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderCreatedEvent(
        Long orderId,
        Long customerId,
        String customerEmail,
        String status,
        BigDecimal totalAmount,
        Instant createdAt,
        List<OrderItemEvent> items
) {
    public record OrderItemEvent(
            String sku,
            int quantity,
            BigDecimal unitPrice
    ) {
    }
}
