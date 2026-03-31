package com.interview.catalog.service;

import com.interview.catalog.domain.Product;
import com.interview.catalog.repository.ProductRepository;
import com.interview.catalog.web.ProductRequest;
import com.interview.catalog.web.ProductResponse;
import com.interview.platform.common.exception.ResourceNotFoundException;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductService")
class ProductServiceTest {

    @Mock ProductRepository repository;
    @InjectMocks ProductService productService;

    private Product savedProduct;

    @BeforeEach
    void setUp() {
        savedProduct = new Product();
        savedProduct.setId(1L);
        savedProduct.setSku("BOOK-ARCH-001");
        savedProduct.setName("Clean Architecture");
        savedProduct.setDescription("Book by Robert C. Martin");
        savedProduct.setPrice(new BigDecimal("49.99"));
        savedProduct.setActive(true);
    }

    // ------------------------------------------------------------------ //
    //  create
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        @DisplayName("persists product and returns mapped response")
        void happyPath() {
            ProductRequest req = new ProductRequest(
                    "BOOK-ARCH-001", "Clean Architecture", "Book by Robert C. Martin",
                    new BigDecimal("49.99"));
            when(repository.save(any(Product.class))).thenReturn(savedProduct);

            ProductResponse response = productService.create(req);

            assertThat(response.id()).isEqualTo(1L);
            assertThat(response.sku()).isEqualTo("BOOK-ARCH-001");
            assertThat(response.name()).isEqualTo("Clean Architecture");
            assertThat(response.description()).isEqualTo("Book by Robert C. Martin");
            assertThat(response.price()).isEqualByComparingTo("49.99");
            assertThat(response.active()).isTrue();
        }

        @Test
        @DisplayName("passes all request fields to the saved entity")
        void fieldsAreMappedCorrectly() {
            ProductRequest req = new ProductRequest(
                    "PEN-001", "Fine Pen", "Smooth writing", new BigDecimal("9.99"));
            when(repository.save(any(Product.class))).thenReturn(savedProduct);

            productService.create(req);

            ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
            verify(repository).save(captor.capture());
            Product entity = captor.getValue();

            assertThat(entity.getSku()).isEqualTo("PEN-001");
            assertThat(entity.getName()).isEqualTo("Fine Pen");
            assertThat(entity.getDescription()).isEqualTo("Smooth writing");
            assertThat(entity.getPrice()).isEqualByComparingTo("9.99");
        }

        @Test
        @DisplayName("new product is active by default")
        void newProductIsActive() {
            ProductRequest req = new ProductRequest(
                    "ITEM-001", "Item", "Desc", new BigDecimal("1.00"));
            when(repository.save(any(Product.class))).thenReturn(savedProduct);

            ProductResponse response = productService.create(req);

            assertThat(response.active()).isTrue();
        }
    }

    // ------------------------------------------------------------------ //
    //  getBySku
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("getBySku")
    class GetBySku {

        @Test
        @DisplayName("returns product response for known active sku")
        void knownActiveSku() {
            when(repository.findBySkuAndActiveTrue("BOOK-ARCH-001"))
                    .thenReturn(Optional.of(savedProduct));

            ProductResponse response = productService.getBySku("BOOK-ARCH-001");

            assertThat(response.sku()).isEqualTo("BOOK-ARCH-001");
            assertThat(response.price()).isEqualByComparingTo("49.99");
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when sku not found")
        void unknownSkuThrows() {
            when(repository.findBySkuAndActiveTrue("UNKNOWN"))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> productService.getBySku("UNKNOWN"))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("UNKNOWN");
        }

        @Test
        @DisplayName("throws ResourceNotFoundException for inactive product (repo returns empty)")
        void inactiveProductNotFound() {
            // Repository method findBySkuAndActiveTrue returns empty for inactive products
            when(repository.findBySkuAndActiveTrue("INACTIVE-SKU"))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> productService.getBySku("INACTIVE-SKU"))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("response correctly maps all product fields")
        void responseHasAllFields() {
            when(repository.findBySkuAndActiveTrue("BOOK-ARCH-001"))
                    .thenReturn(Optional.of(savedProduct));

            ProductResponse response = productService.getBySku("BOOK-ARCH-001");

            assertThat(response.id()).isEqualTo(1L);
            assertThat(response.sku()).isEqualTo("BOOK-ARCH-001");
            assertThat(response.name()).isEqualTo("Clean Architecture");
            assertThat(response.description()).isEqualTo("Book by Robert C. Martin");
            assertThat(response.active()).isTrue();
        }
    }
}
