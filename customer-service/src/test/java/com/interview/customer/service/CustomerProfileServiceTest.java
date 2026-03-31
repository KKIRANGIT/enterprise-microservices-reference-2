package com.interview.customer.service;

import com.interview.customer.domain.CustomerProfile;
import com.interview.customer.repository.CustomerProfileRepository;
import com.interview.customer.web.CustomerProfileRequest;
import com.interview.customer.web.CustomerProfileResponse;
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

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("CustomerProfileService")
class CustomerProfileServiceTest {

    @Mock CustomerProfileRepository repository;
    @InjectMocks CustomerProfileService customerProfileService;

    private CustomerProfile existingProfile;

    @BeforeEach
    void setUp() {
        existingProfile = new CustomerProfile();
        existingProfile.setId(10L);
        existingProfile.setAuthUserId(1L);
        existingProfile.setEmail("alice@example.com");
        existingProfile.setFullName("Alice Smith");
        existingProfile.setPhone("+1-555-1234");
    }

    // ------------------------------------------------------------------ //
    //  upsert – create
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("upsert – create new profile")
    class UpsertCreate {

        @Test
        @DisplayName("creates and returns new profile when none exists for authUserId")
        void createsNewProfile() {
            CustomerProfileRequest req = new CustomerProfileRequest(
                    1L, "alice@example.com", "Alice Smith", "+1-555-1234");
            when(repository.findByAuthUserId(1L)).thenReturn(Optional.empty());
            when(repository.save(any(CustomerProfile.class))).thenReturn(existingProfile);

            CustomerProfileResponse response = customerProfileService.upsert(req);

            assertThat(response.id()).isEqualTo(10L);
            assertThat(response.authUserId()).isEqualTo(1L);
            assertThat(response.email()).isEqualTo("alice@example.com");
            assertThat(response.fullName()).isEqualTo("Alice Smith");
            assertThat(response.phone()).isEqualTo("+1-555-1234");
        }

        @Test
        @DisplayName("saves a new CustomerProfile entity with the request data")
        void savesNewEntity() {
            CustomerProfileRequest req = new CustomerProfileRequest(
                    2L, "bob@example.com", "Bob Jones", "+1-555-9999");
            CustomerProfile saved = new CustomerProfile();
            saved.setId(11L);
            saved.setAuthUserId(2L);
            saved.setEmail("bob@example.com");
            saved.setFullName("Bob Jones");
            saved.setPhone("+1-555-9999");

            when(repository.findByAuthUserId(2L)).thenReturn(Optional.empty());
            when(repository.save(any(CustomerProfile.class))).thenReturn(saved);

            customerProfileService.upsert(req);

            ArgumentCaptor<CustomerProfile> captor = ArgumentCaptor.forClass(CustomerProfile.class);
            verify(repository).save(captor.capture());
            assertThat(captor.getValue().getAuthUserId()).isEqualTo(2L);
            assertThat(captor.getValue().getEmail()).isEqualTo("bob@example.com");
        }
    }

    // ------------------------------------------------------------------ //
    //  upsert – update
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("upsert – update existing profile")
    class UpsertUpdate {

        @Test
        @DisplayName("updates existing profile when one already exists for authUserId")
        void updatesExistingProfile() {
            CustomerProfileRequest req = new CustomerProfileRequest(
                    1L, "alice-new@example.com", "Alice Updated", "+1-555-0000");
            when(repository.findByAuthUserId(1L)).thenReturn(Optional.of(existingProfile));
            when(repository.save(any(CustomerProfile.class))).thenReturn(existingProfile);

            customerProfileService.upsert(req);

            ArgumentCaptor<CustomerProfile> captor = ArgumentCaptor.forClass(CustomerProfile.class);
            verify(repository).save(captor.capture());
            CustomerProfile updated = captor.getValue();

            assertThat(updated.getEmail()).isEqualTo("alice-new@example.com");
            assertThat(updated.getFullName()).isEqualTo("Alice Updated");
            assertThat(updated.getPhone()).isEqualTo("+1-555-0000");
        }

        @Test
        @DisplayName("reuses the same profile entity (same id) on update")
        void reusesSameEntity() {
            CustomerProfileRequest req = new CustomerProfileRequest(
                    1L, "alice@example.com", "Alice Smith", "+1-555-1234");
            when(repository.findByAuthUserId(1L)).thenReturn(Optional.of(existingProfile));
            when(repository.save(any(CustomerProfile.class))).thenReturn(existingProfile);

            CustomerProfileResponse response = customerProfileService.upsert(req);

            assertThat(response.id()).isEqualTo(10L);
        }
    }

    // ------------------------------------------------------------------ //
    //  getByEmail
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("getByEmail")
    class GetByEmail {

        @Test
        @DisplayName("returns profile for known email")
        void knownEmail() {
            when(repository.findByEmail("alice@example.com"))
                    .thenReturn(Optional.of(existingProfile));

            CustomerProfileResponse response = customerProfileService.getByEmail("alice@example.com");

            assertThat(response.email()).isEqualTo("alice@example.com");
            assertThat(response.fullName()).isEqualTo("Alice Smith");
            assertThat(response.phone()).isEqualTo("+1-555-1234");
        }

        @Test
        @DisplayName("throws ResourceNotFoundException for unknown email")
        void unknownEmailThrows() {
            when(repository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> customerProfileService.getByEmail("nobody@example.com"))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("nobody@example.com");
        }

        @Test
        @DisplayName("response includes all fields from the stored profile")
        void allFieldsMapped() {
            when(repository.findByEmail("alice@example.com"))
                    .thenReturn(Optional.of(existingProfile));

            CustomerProfileResponse response = customerProfileService.getByEmail("alice@example.com");

            assertThat(response.id()).isEqualTo(10L);
            assertThat(response.authUserId()).isEqualTo(1L);
            assertThat(response.email()).isEqualTo("alice@example.com");
            assertThat(response.fullName()).isEqualTo("Alice Smith");
            assertThat(response.phone()).isEqualTo("+1-555-1234");
        }
    }
}
