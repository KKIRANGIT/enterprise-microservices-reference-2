package com.interview.order.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interview.order.client.InventoryClient;
import com.interview.order.domain.CustomerOrder;
import com.interview.order.domain.CustomerOrderItem;
import com.interview.order.domain.OrderOutboxEvent;
import com.interview.order.domain.OrderStatus;
import com.interview.order.repository.CustomerOrderRepository;
import com.interview.order.repository.OrderOutboxEventRepository;
import com.interview.order.web.CreateOrderRequest;
import com.interview.order.web.InventoryReservationRequest;
import com.interview.order.web.OrderResponse;
import com.interview.platform.common.event.OrderCreatedEvent;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class OrderService {

    private final CustomerOrderRepository orderRepository;
    private final OrderOutboxEventRepository outboxRepository;
    private final InventoryClient inventoryClient;
    private final ObjectMapper objectMapper;

    public OrderService(CustomerOrderRepository orderRepository,
                        OrderOutboxEventRepository outboxRepository,
                        InventoryClient inventoryClient,
                        ObjectMapper objectMapper) {
        this.orderRepository = orderRepository;
        this.outboxRepository = outboxRepository;
        this.inventoryClient = inventoryClient;
        this.objectMapper = objectMapper;
    }

    @Transactional
    @Retry(name = "inventoryClient")
    @CircuitBreaker(name = "inventoryClient")
    public OrderResponse create(CreateOrderRequest request) {
        // Reserve stock first. In a production design this would be part of a saga.
        request.items().forEach(item -> inventoryClient.reserve(new InventoryReservationRequest(item.sku(), item.quantity())));

        CustomerOrder order = new CustomerOrder();
        order.setCustomerId(request.customerId());
        order.setCustomerEmail(request.customerEmail());
        order.setStatus(OrderStatus.CREATED);
        order.setTotalAmount(request.items().stream()
                .map(item -> item.unitPrice().multiply(BigDecimal.valueOf(item.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add));

        request.items().forEach(item -> {
            CustomerOrderItem orderItem = new CustomerOrderItem();
            orderItem.setSku(item.sku());
            orderItem.setQuantity(item.quantity());
            orderItem.setUnitPrice(item.unitPrice());
            order.addItem(orderItem);
        });

        CustomerOrder savedOrder = orderRepository.save(order);

        OrderCreatedEvent event = new OrderCreatedEvent(
                savedOrder.getId(),
                savedOrder.getCustomerId(),
                savedOrder.getCustomerEmail(),
                savedOrder.getStatus().name(),
                savedOrder.getTotalAmount(),
                savedOrder.getCreatedAt().toInstant(),
                savedOrder.getItems().stream()
                        .map(item -> new OrderCreatedEvent.OrderItemEvent(item.getSku(), item.getQuantity(), item.getUnitPrice()))
                        .toList()
        );

        outboxRepository.save(toOutbox(savedOrder.getId(), event));

        return map(savedOrder);
    }

    private OrderOutboxEvent toOutbox(Long orderId, OrderCreatedEvent event) {
        OrderOutboxEvent outboxEvent = new OrderOutboxEvent();
        outboxEvent.setAggregateId(orderId);
        outboxEvent.setEventType("OrderCreated");
        try {
            outboxEvent.setPayloadJson(objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize order event", e);
        }
        return outboxEvent;
    }

    private OrderResponse map(CustomerOrder order) {
        return new OrderResponse(
                order.getId(),
                order.getCustomerEmail(),
                order.getStatus().name(),
                order.getTotalAmount(),
                order.getItems().stream()
                        .map(item -> new OrderResponse.OrderItemResponse(item.getSku(), item.getQuantity(), item.getUnitPrice()))
                        .toList()
        );
    }
}
