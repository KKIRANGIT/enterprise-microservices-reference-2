package com.interview.inventory.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.interview.inventory.service.InventoryService;
import com.interview.platform.common.exception.BusinessException;
import com.interview.platform.common.exception.ResourceNotFoundException;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        value = InventoryController.class,
        excludeAutoConfiguration = {SecurityAutoConfiguration.class, SecurityFilterAutoConfiguration.class}
)
@DisplayName("InventoryController")
class InventoryControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean  InventoryService inventoryService;

    // ------------------------------------------------------------------ //
    //  GET /api/inventory/{sku}
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("GET /api/inventory/{sku}")
    class GetBySku {

        @Test
        @DisplayName("200 – returns inventory details for known sku")
        void knownSku() throws Exception {
            when(inventoryService.getBySku("BOOK-ARCH-001"))
                    .thenReturn(new InventoryResponse("BOOK-ARCH-001", 100));

            mockMvc.perform(get("/api/inventory/BOOK-ARCH-001"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("Inventory fetched"))
                    .andExpect(jsonPath("$.data.sku").value("BOOK-ARCH-001"))
                    .andExpect(jsonPath("$.data.availableQuantity").value(100));
        }

        @Test
        @DisplayName("500 – service throws ResourceNotFoundException for unknown sku")
        void unknownSku() throws Exception {
            when(inventoryService.getBySku("GHOST"))
                    .thenThrow(new ResourceNotFoundException("Inventory not found for sku: GHOST"));

            mockMvc.perform(get("/api/inventory/GHOST"))
                    .andExpect(status().is5xxServerError());
        }
    }

    // ------------------------------------------------------------------ //
    //  POST /api/inventory/internal/reserve
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("POST /api/inventory/internal/reserve")
    class Reserve {

        @Test
        @DisplayName("200 – returns updated quantity after reservation")
        void successfulReservation() throws Exception {
            InventoryReservationRequest req = new InventoryReservationRequest("BOOK-ARCH-001", 5);
            when(inventoryService.reserve(any(InventoryReservationRequest.class)))
                    .thenReturn(new InventoryResponse("BOOK-ARCH-001", 95));

            mockMvc.perform(post("/api/inventory/internal/reserve")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("Inventory reserved"))
                    .andExpect(jsonPath("$.data.availableQuantity").value(95));
        }

        @Test
        @DisplayName("400 – validation fails when quantity is zero")
        void zeroQuantityReturns400() throws Exception {
            mockMvc.perform(post("/api/inventory/internal/reserve")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"sku\":\"BOOK-ARCH-001\",\"quantity\":0}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("400 – validation fails when sku is blank")
        void blankSkuReturns400() throws Exception {
            mockMvc.perform(post("/api/inventory/internal/reserve")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"sku\":\"\",\"quantity\":5}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("500 – service throws BusinessException for insufficient stock")
        void insufficientStock() throws Exception {
            InventoryReservationRequest req = new InventoryReservationRequest("BOOK-ARCH-001", 999);
            when(inventoryService.reserve(any()))
                    .thenThrow(new BusinessException("Insufficient inventory for sku: BOOK-ARCH-001"));

            mockMvc.perform(post("/api/inventory/internal/reserve")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().is5xxServerError());
        }
    }

    // ------------------------------------------------------------------ //
    //  POST /api/inventory/internal/release
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("POST /api/inventory/internal/release")
    class Release {

        @Test
        @DisplayName("200 – returns updated quantity after release")
        void successfulRelease() throws Exception {
            InventoryReservationRequest req = new InventoryReservationRequest("BOOK-ARCH-001", 5);
            when(inventoryService.release(any(InventoryReservationRequest.class)))
                    .thenReturn(new InventoryResponse("BOOK-ARCH-001", 100));

            mockMvc.perform(post("/api/inventory/internal/release")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("Inventory released"))
                    .andExpect(jsonPath("$.data.availableQuantity").value(100));
        }

        @Test
        @DisplayName("400 – validation fails when quantity is negative")
        void negativeQuantityReturns400() throws Exception {
            mockMvc.perform(post("/api/inventory/internal/release")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"sku\":\"BOOK-ARCH-001\",\"quantity\":-1}"))
                    .andExpect(status().isBadRequest());
        }
    }
}
