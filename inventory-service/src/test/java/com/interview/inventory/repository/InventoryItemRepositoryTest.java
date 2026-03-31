package com.interview.inventory.repository;

import com.interview.inventory.domain.InventoryItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.TestPropertySource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Slice test for InventoryItemRepository using H2 in-memory database.
 * Flyway disabled; Hibernate generates schema from JPA annotations.
 */
@DataJpaTest
@TestPropertySource(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.datasource.url=jdbc:h2:mem:inventory-test;DB_CLOSE_DELAY=-1"
})
@DisplayName("InventoryItemRepository")
class InventoryItemRepositoryTest {

    @Autowired TestEntityManager em;
    @Autowired InventoryItemRepository repository;

    @BeforeEach
    void setUp() {
        InventoryItem book = new InventoryItem();
        book.setSku("BOOK-ARCH-001");
        book.setAvailableQuantity(100);
        em.persistAndFlush(book);

        InventoryItem pen = new InventoryItem();
        pen.setSku("PEN-001");
        pen.setAvailableQuantity(0);
        em.persistAndFlush(pen);

        em.clear();
    }

    // ------------------------------------------------------------------ //
    //  findBySku
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("findBySku")
    class FindBySku {

        @Test
        @DisplayName("returns item for existing sku")
        void existingSku() {
            Optional<InventoryItem> result = repository.findBySku("BOOK-ARCH-001");

            assertThat(result).isPresent();
            assertThat(result.get().getAvailableQuantity()).isEqualTo(100);
        }

        @Test
        @DisplayName("returns empty Optional for unknown sku")
        void unknownSku() {
            assertThat(repository.findBySku("NOT-EXIST")).isEmpty();
        }

        @Test
        @DisplayName("returns item with zero quantity")
        void zeroQuantityItem() {
            Optional<InventoryItem> result = repository.findBySku("PEN-001");

            assertThat(result).isPresent();
            assertThat(result.get().getAvailableQuantity()).isEqualTo(0);
        }
    }

    // ------------------------------------------------------------------ //
    //  Optimistic locking (@Version)
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("optimistic locking")
    class OptimisticLocking {

        @Test
        @DisplayName("version is initialized to 0 on first persist")
        void versionInitializedOnPersist() {
            InventoryItem item = new InventoryItem();
            item.setSku("NEW-SKU-001");
            item.setAvailableQuantity(50);

            InventoryItem saved = repository.saveAndFlush(item);

            assertThat(saved.getVersion()).isNotNull().isEqualTo(0L);
        }

        @Test
        @DisplayName("version increments after each update")
        void versionIncrementsOnUpdate() {
            InventoryItem item = repository.findBySku("BOOK-ARCH-001").orElseThrow();
            Long originalVersion = item.getVersion();

            item.setAvailableQuantity(90);
            InventoryItem updated = repository.saveAndFlush(item);

            assertThat(updated.getVersion()).isEqualTo(originalVersion + 1);
        }
    }

    // ------------------------------------------------------------------ //
    //  save
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("save")
    class Save {

        @Test
        @DisplayName("persists new item and assigns generated id")
        void persistsNewItem() {
            InventoryItem item = new InventoryItem();
            item.setSku("WIDGET-999");
            item.setAvailableQuantity(200);

            InventoryItem saved = repository.save(item);

            assertThat(saved.getId()).isNotNull().isPositive();
            assertThat(repository.findBySku("WIDGET-999")).isPresent();
        }

        @Test
        @DisplayName("updates available quantity in place")
        void updatesQuantity() {
            InventoryItem item = repository.findBySku("BOOK-ARCH-001").orElseThrow();
            item.setAvailableQuantity(42);
            repository.saveAndFlush(item);

            em.clear();

            InventoryItem reloaded = repository.findBySku("BOOK-ARCH-001").orElseThrow();
            assertThat(reloaded.getAvailableQuantity()).isEqualTo(42);
        }
    }
}
