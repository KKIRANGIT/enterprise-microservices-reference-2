package com.interview.auth.repository;

import com.interview.auth.domain.Role;
import com.interview.auth.domain.UserAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.TestPropertySource;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Slice test for UserAccountRepository using an in-memory H2 database.
 * Flyway is disabled; Hibernate creates the schema from JPA annotations.
 */
@DataJpaTest
@TestPropertySource(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.datasource.url=jdbc:h2:mem:auth-test;DB_CLOSE_DELAY=-1"
})
@DisplayName("UserAccountRepository")
class UserAccountRepositoryTest {

    @Autowired TestEntityManager em;
    @Autowired UserAccountRepository repository;

    private UserAccount alice;
    private UserAccount bob;

    @BeforeEach
    void setUp() {
        alice = new UserAccount();
        alice.setEmail("alice@example.com");
        alice.setFullName("Alice Smith");
        alice.setPasswordHash("$2a$10$hash1");
        alice.setRoles(Set.of(Role.CUSTOMER));

        bob = new UserAccount();
        bob.setEmail("bob@example.com");
        bob.setFullName("Bob Jones");
        bob.setPasswordHash("$2a$10$hash2");
        bob.setRoles(Set.of(Role.ADMIN));

        em.persistAndFlush(alice);
        em.persistAndFlush(bob);
        em.clear();
    }

    // ------------------------------------------------------------------ //
    //  findByEmail
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("findByEmail")
    class FindByEmail {

        @Test
        @DisplayName("returns account for known email")
        void returnsAccountForKnownEmail() {
            Optional<UserAccount> result = repository.findByEmail("alice@example.com");

            assertThat(result).isPresent();
            assertThat(result.get().getFullName()).isEqualTo("Alice Smith");
        }

        @Test
        @DisplayName("returns empty Optional for unknown email")
        void returnsEmptyForUnknownEmail() {
            Optional<UserAccount> result = repository.findByEmail("nobody@example.com");

            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("loads roles eagerly")
        void loadsRolesEagerly() {
            Optional<UserAccount> result = repository.findByEmail("bob@example.com");

            assertThat(result).isPresent();
            assertThat(result.get().getRoles()).containsExactly(Role.ADMIN);
        }
    }

    // ------------------------------------------------------------------ //
    //  existsByEmail
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("existsByEmail")
    class ExistsByEmail {

        @Test
        @DisplayName("returns true for existing email")
        void trueForExistingEmail() {
            assertThat(repository.existsByEmail("alice@example.com")).isTrue();
        }

        @Test
        @DisplayName("returns false for non-existent email")
        void falseForMissingEmail() {
            assertThat(repository.existsByEmail("ghost@example.com")).isFalse();
        }

        @Test
        @DisplayName("is case-sensitive (different case = different user)")
        void caseSensitiveEmail() {
            // Default collation in H2 is case-sensitive for = operator
            assertThat(repository.existsByEmail("Alice@Example.Com")).isFalse();
        }
    }

    // ------------------------------------------------------------------ //
    //  save / uniqueness constraint
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("save")
    class Save {

        @Test
        @DisplayName("persists a new account and assigns a generated id")
        void persistsAccountWithGeneratedId() {
            UserAccount carol = new UserAccount();
            carol.setEmail("carol@example.com");
            carol.setFullName("Carol White");
            carol.setPasswordHash("$2a$10$hash3");
            carol.setRoles(Set.of(Role.CUSTOMER));

            UserAccount saved = repository.save(carol);

            assertThat(saved.getId()).isNotNull().isPositive();
            assertThat(repository.findByEmail("carol@example.com")).isPresent();
        }
    }
}
