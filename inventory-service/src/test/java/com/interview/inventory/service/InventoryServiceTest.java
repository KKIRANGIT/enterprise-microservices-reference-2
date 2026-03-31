package com.interview.inventory.service;

import com.interview.inventory.domain.InventoryItem;
import com.interview.inventory.repository.InventoryItemRepository;
import com.interview.inventory.web.InventoryReservationRequest;
import com.interview.inventory.web.InventoryResponse;
import com.interview.platform.common.exception.BusinessException;
import com.interview.platform.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("InventoryService")
class InventoryServiceTest {

    @Mock InventoryItemRepository repository;
    @InjectMocks InventoryService inventoryService;

    private InventoryItem book;

    @BeforeEach
    void setUp() {
        book = new InventoryItem();
        book.setId(1L);
        book.setSku("BOOK-ARCH-001");
        book.setAvailableQuantity(100);
    }

    // ------------------------------------------------------------------ //
    //  getBySku
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("getBySku")
    class GetBySku {

        @Test
        @DisplayName("returns sku and quantity for a known item")
        void happyPath() {
            when(repository.findBySku("BOOK-ARCH-001")).thenReturn(Optional.of(book));

            InventoryResponse response = inventoryService.getBySku("BOOK-ARCH-001");

            assertThat(response.sku()).isEqualTo("BOOK-ARCH-001");
            assertThat(response.availableQuantity()).isEqualTo(100);
        }

        @Test
        @DisplayName("throws ResourceNotFoundException for unknown sku")
        void unknownSkuThrows() {
            when(repository.findBySku("UNKNOWN")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> inventoryService.getBySku("UNKNOWN"))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("UNKNOWN");
        }
    }

    // ------------------------------------------------------------------ //
    //  reserve
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("reserve")
    class Reserve {

        @Test
        @DisplayName("deducts requested quantity from available stock")
        void deductsQuantity() {
            when(repository.findBySku("BOOK-ARCH-001")).thenReturn(Optional.of(book));

            InventoryResponse response = inventoryService.reserve(
                    new InventoryReservationRequest("BOOK-ARCH-001", 10));

            assertThat(response.availableQuantity()).isEqualTo(90);
            assertThat(book.getAvailableQuantity()).isEqualTo(90);
        }

        @Test
        @DisplayName("allows reserving exactly the available quantity (stock goes to 0)")
        void exactQuantityAllowed() {
            book.setAvailableQuantity(10);
            when(repository.findBySku("BOOK-ARCH-001")).thenReturn(Optional.of(book));

            InventoryResponse response = inventoryService.reserve(
                    new InventoryReservationRequest("BOOK-ARCH-001", 10));

            assertThat(response.availableQuantity()).isEqualTo(0);
        }

        @Test
        @DisplayName("throws BusinessException when stock is insufficient")
        void insufficientStockThrows() {
            book.setAvailableQuantity(5);
            when(repository.findBySku("BOOK-ARCH-001")).thenReturn(Optional.of(book));

            assertThatThrownBy(() -> inventoryService.reserve(
                    new InventoryReservationRequest("BOOK-ARCH-001", 10)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("Insufficient inventory")
                    .hasMessageContaining("BOOK-ARCH-001");
        }

        @Test
        @DisplayName("throws BusinessException even for off-by-one (quantity = stock + 1)")
        void offByOneThrows() {
            book.setAvailableQuantity(9);
            when(repository.findBySku("BOOK-ARCH-001")).thenReturn(Optional.of(book));

            assertThatThrownBy(() -> inventoryService.reserve(
                    new InventoryReservationRequest("BOOK-ARCH-001", 10)))
                    .isInstanceOf(BusinessException.class);
        }

        @Test
        @DisplayName("throws ResourceNotFoundException for unknown sku")
        void unknownSkuThrows() {
            when(repository.findBySku("MISSING")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> inventoryService.reserve(
                    new InventoryReservationRequest("MISSING", 1)))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("does not mutate stock when sku not found")
        void stockUnchangedOnMissingSku() {
            int originalQty = book.getAvailableQuantity();
            when(repository.findBySku("MISSING")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> inventoryService.reserve(
                    new InventoryReservationRequest("MISSING", 5)))
                    .isInstanceOf(ResourceNotFoundException.class);

            assertThat(book.getAvailableQuantity()).isEqualTo(originalQty);
        }
    }

    // ------------------------------------------------------------------ //
    //  release
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("release")
    class Release {

        @Test
        @DisplayName("adds released quantity back to stock")
        void addsQuantityBack() {
            book.setAvailableQuantity(90);
            when(repository.findBySku("BOOK-ARCH-001")).thenReturn(Optional.of(book));

            InventoryResponse response = inventoryService.release(
                    new InventoryReservationRequest("BOOK-ARCH-001", 10));

            assertThat(response.availableQuantity()).isEqualTo(100);
            assertThat(book.getAvailableQuantity()).isEqualTo(100);
        }

        @Test
        @DisplayName("can release when current stock is zero")
        void releasesFromZeroStock() {
            book.setAvailableQuantity(0);
            when(repository.findBySku("BOOK-ARCH-001")).thenReturn(Optional.of(book));

            InventoryResponse response = inventoryService.release(
                    new InventoryReservationRequest("BOOK-ARCH-001", 5));

            assertThat(response.availableQuantity()).isEqualTo(5);
        }

        @Test
        @DisplayName("throws ResourceNotFoundException for unknown sku")
        void unknownSkuThrows() {
            when(repository.findBySku("MISSING")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> inventoryService.release(
                    new InventoryReservationRequest("MISSING", 5)))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("MISSING");
        }
    }
}
