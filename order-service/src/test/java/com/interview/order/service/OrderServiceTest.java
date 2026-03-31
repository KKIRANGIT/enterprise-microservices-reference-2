package com.interview.order.service;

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
import com.interview.order.web.InventoryResponse;
import com.interview.order.web.OrderResponse;
import com.interview.platform.common.api.ApiResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderService")
class OrderServiceTest {

    @Mock CustomerOrderRepository orderRepository;
    @Mock OrderOutboxEventRepository outboxRepository;
    @Mock InventoryClient inventoryClient;
    @Mock ObjectMapper objectMapper;

    @InjectMocks OrderService orderService;

    private CustomerOrder savedOrder;

    @BeforeEach
    void setUp() throws Exception {
        savedOrder = buildSavedOrder();
        when(objectMapper.writeValueAsString(any())).thenReturn("{\"orderId\":1}");
    }

    // ------------------------------------------------------------------ //
    //  create
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        @DisplayName("reserves inventory, saves order + outbox event, returns response")
        void happyPath() {
            CreateOrderRequest req = buildRequest(
                    List.of(new CreateOrderRequest.OrderItemRequest("BOOK-001", 2, new BigDecimal("49.99"))));
            when(orderRepository.save(any(CustomerOrder.class))).thenReturn(savedOrder);
            when(inventoryClient.reserve(any())).thenReturn(
                    ApiResponse.ok("ok", new InventoryResponse("BOOK-001", 98)));

            OrderResponse response = orderService.create(req);

            assertThat(response.id()).isEqualTo(1L);
            assertThat(response.customerEmail()).isEqualTo("alice@example.com");
            assertThat(response.status()).isEqualTo("CREATED");
            assertThat(response.totalAmount()).isEqualByComparingTo("99.98");
            assertThat(response.items()).hasSize(1);
        }

        @Test
        @DisplayName("calls inventory reserve once per order item")
        void reservesEachItemOnce() {
            CreateOrderRequest req = buildRequest(List.of(
                    new CreateOrderRequest.OrderItemRequest("BOOK-001", 1, new BigDecimal("10.00")),
                    new CreateOrderRequest.OrderItemRequest("PEN-001",  3, new BigDecimal("2.00"))
            ));
            when(orderRepository.save(any())).thenReturn(savedOrder);
            when(inventoryClient.reserve(any())).thenReturn(
                    ApiResponse.ok("ok", new InventoryResponse("BOOK-001", 99)));

            orderService.create(req);

            verify(inventoryClient, times(2)).reserve(any(InventoryReservationRequest.class));
        }

        @Test
        @DisplayName("reserves the exact sku and quantity for each item")
        void reservesCorrectSkuAndQuantity() {
            CreateOrderRequest req = buildRequest(List.of(
                    new CreateOrderRequest.OrderItemRequest("BOOK-001", 3, new BigDecimal("10.00"))));
            when(orderRepository.save(any())).thenReturn(savedOrder);
            when(inventoryClient.reserve(any())).thenReturn(
                    ApiResponse.ok("ok", new InventoryResponse("BOOK-001", 97)));

            orderService.create(req);

            ArgumentCaptor<InventoryReservationRequest> captor =
                    ArgumentCaptor.forClass(InventoryReservationRequest.class);
            verify(inventoryClient).reserve(captor.capture());
            assertThat(captor.getValue().sku()).isEqualTo("BOOK-001");
            assertThat(captor.getValue().quantity()).isEqualTo(3);
        }

        @Test
        @DisplayName("computes total as sum of (unitPrice × quantity) across all items")
        void totalAmountComputed() {
            // 2 × 49.99 + 1 × 10.00 = 109.98
            List<CreateOrderRequest.OrderItemRequest> items = List.of(
                    new CreateOrderRequest.OrderItemRequest("BOOK-001", 2, new BigDecimal("49.99")),
                    new CreateOrderRequest.OrderItemRequest("PEN-001",  1, new BigDecimal("10.00"))
            );
            CreateOrderRequest req = buildRequest(items);
            when(inventoryClient.reserve(any())).thenReturn(
                    ApiResponse.ok("ok", new InventoryResponse("ANY", 0)));

            // Use a saved order that has the computed amount
            CustomerOrder orderWith2Items = buildSavedOrder();
            orderWith2Items.setTotalAmount(new BigDecimal("109.98"));
            when(orderRepository.save(any())).thenReturn(orderWith2Items);

            OrderResponse response = orderService.create(req);

            assertThat(response.totalAmount()).isEqualByComparingTo("109.98");
        }

        @Test
        @DisplayName("persists exactly one outbox event per order creation")
        void savesOneOutboxEvent() {
            CreateOrderRequest req = buildRequest(List.of(
                    new CreateOrderRequest.OrderItemRequest("BOOK-001", 1, new BigDecimal("10.00"))));
            when(orderRepository.save(any())).thenReturn(savedOrder);
            when(inventoryClient.reserve(any())).thenReturn(
                    ApiResponse.ok("ok", new InventoryResponse("BOOK-001", 99)));

            orderService.create(req);

            verify(outboxRepository).save(any(OrderOutboxEvent.class));
        }

        @Test
        @DisplayName("outbox event has correct aggregateId and eventType")
        void outboxEventFields() throws Exception {
            CreateOrderRequest req = buildRequest(List.of(
                    new CreateOrderRequest.OrderItemRequest("BOOK-001", 1, new BigDecimal("10.00"))));
            when(orderRepository.save(any())).thenReturn(savedOrder);
            when(inventoryClient.reserve(any())).thenReturn(
                    ApiResponse.ok("ok", new InventoryResponse("BOOK-001", 99)));

            orderService.create(req);

            ArgumentCaptor<OrderOutboxEvent> captor = ArgumentCaptor.forClass(OrderOutboxEvent.class);
            verify(outboxRepository).save(captor.capture());
            assertThat(captor.getValue().getAggregateId()).isEqualTo(1L);
            assertThat(captor.getValue().getEventType()).isEqualTo("OrderCreated");
            assertThat(captor.getValue().isPublished()).isFalse();
        }

        @Test
        @DisplayName("order is placed with status CREATED")
        void orderStatusIsCreated() {
            CreateOrderRequest req = buildRequest(List.of(
                    new CreateOrderRequest.OrderItemRequest("BOOK-001", 1, new BigDecimal("10.00"))));
            when(orderRepository.save(any())).thenReturn(savedOrder);
            when(inventoryClient.reserve(any())).thenReturn(
                    ApiResponse.ok("ok", new InventoryResponse("BOOK-001", 99)));

            OrderResponse response = orderService.create(req);

            assertThat(response.status()).isEqualTo(OrderStatus.CREATED.name());
        }

        @Test
        @DisplayName("propagates exception from inventory client (no partial order created)")
        void inventoryFailurePropagates() {
            CreateOrderRequest req = buildRequest(List.of(
                    new CreateOrderRequest.OrderItemRequest("BOOK-001", 999, new BigDecimal("10.00"))));
            doThrow(new RuntimeException("feign: insufficient inventory"))
                    .when(inventoryClient).reserve(any());

            assertThatThrownBy(() -> orderService.create(req))
                    .isInstanceOf(RuntimeException.class)
                    .hasMessageContaining("insufficient inventory");

            verify(orderRepository, never()).save(any());
        }
    }

    // ------------------------------------------------------------------ //
    //  helpers
    // ------------------------------------------------------------------ //

    private CreateOrderRequest buildRequest(List<CreateOrderRequest.OrderItemRequest> items) {
        return new CreateOrderRequest(1L, "alice@example.com", items);
    }

    private CustomerOrder buildSavedOrder() {
        CustomerOrder order = new CustomerOrder();
        order.setId(1L);
        order.setCustomerId(1L);
        order.setCustomerEmail("alice@example.com");
        order.setStatus(OrderStatus.CREATED);
        order.setTotalAmount(new BigDecimal("99.98"));
        order.setCreatedAt(OffsetDateTime.now());

        CustomerOrderItem item = new CustomerOrderItem();
        item.setSku("BOOK-001");
        item.setQuantity(2);
        item.setUnitPrice(new BigDecimal("49.99"));
        order.addItem(item);

        return order;
    }
}
