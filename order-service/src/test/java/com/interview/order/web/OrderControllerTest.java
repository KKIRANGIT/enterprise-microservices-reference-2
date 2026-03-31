package com.interview.order.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.interview.order.domain.OrderStatus;
import com.interview.order.service.OrderService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        value = OrderController.class,
        excludeAutoConfiguration = {SecurityAutoConfiguration.class, SecurityFilterAutoConfiguration.class}
)
@DisplayName("OrderController")
class OrderControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean  OrderService orderService;

    private static final OrderResponse SAMPLE_RESPONSE = new OrderResponse(
            1L,
            "alice@example.com",
            OrderStatus.CREATED.name(),
            new BigDecimal("99.98"),
            List.of(new OrderResponse.OrderItemResponse("BOOK-001", 2, new BigDecimal("49.99")))
    );

    // ------------------------------------------------------------------ //
    //  POST /api/orders
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("POST /api/orders")
    class CreateOrder {

        @Test
        @DisplayName("200 – returns created order with CREATED status")
        void successfulOrder() throws Exception {
            when(orderService.create(any(CreateOrderRequest.class))).thenReturn(SAMPLE_RESPONSE);

            CreateOrderRequest req = buildValidRequest();

            mockMvc.perform(post("/api/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("Order created successfully"))
                    .andExpect(jsonPath("$.data.id").value(1))
                    .andExpect(jsonPath("$.data.customerEmail").value("alice@example.com"))
                    .andExpect(jsonPath("$.data.status").value("CREATED"))
                    .andExpect(jsonPath("$.data.totalAmount").value(99.98))
                    .andExpect(jsonPath("$.data.items").isArray())
                    .andExpect(jsonPath("$.data.items[0].sku").value("BOOK-001"))
                    .andExpect(jsonPath("$.data.items[0].quantity").value(2));
        }

        @Test
        @DisplayName("400 – missing customerId")
        void missingCustomerId() throws Exception {
            String json = """
                    {
                      "customerEmail": "alice@example.com",
                      "items": [{"sku":"BOOK-001","quantity":1,"unitPrice":10.00}]
                    }
                    """;

            mockMvc.perform(post("/api/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("400 – empty items list")
        void emptyItemsList() throws Exception {
            String json = """
                    {
                      "customerId": 1,
                      "customerEmail": "alice@example.com",
                      "items": []
                    }
                    """;

            mockMvc.perform(post("/api/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("400 – item quantity less than 1")
        void invalidItemQuantity() throws Exception {
            String json = """
                    {
                      "customerId": 1,
                      "customerEmail": "alice@example.com",
                      "items": [{"sku":"BOOK-001","quantity":0,"unitPrice":10.00}]
                    }
                    """;

            mockMvc.perform(post("/api/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("400 – item missing unitPrice")
        void missingUnitPrice() throws Exception {
            String json = """
                    {
                      "customerId": 1,
                      "customerEmail": "alice@example.com",
                      "items": [{"sku":"BOOK-001","quantity":1}]
                    }
                    """;

            mockMvc.perform(post("/api/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("400 – item missing sku")
        void missingSkuInItem() throws Exception {
            String json = """
                    {
                      "customerId": 1,
                      "customerEmail": "alice@example.com",
                      "items": [{"quantity":1,"unitPrice":10.00}]
                    }
                    """;

            mockMvc.perform(post("/api/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("500 – service exception (e.g. inventory unavailable) bubbles up")
        void serviceExceptionBubblesUp() throws Exception {
            when(orderService.create(any())).thenThrow(new RuntimeException("Inventory unavailable"));

            mockMvc.perform(post("/api/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(buildValidRequest())))
                    .andExpect(status().is5xxServerError());
        }
    }

    // ------------------------------------------------------------------ //
    //  helper
    // ------------------------------------------------------------------ //

    private CreateOrderRequest buildValidRequest() {
        return new CreateOrderRequest(
                1L,
                "alice@example.com",
                List.of(new CreateOrderRequest.OrderItemRequest("BOOK-001", 2, new BigDecimal("49.99")))
        );
    }
}
