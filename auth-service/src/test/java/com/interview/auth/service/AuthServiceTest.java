package com.interview.auth.service;

import com.interview.auth.domain.Role;
import com.interview.auth.domain.UserAccount;
import com.interview.auth.repository.UserAccountRepository;
import com.interview.auth.web.AuthResponse;
import com.interview.auth.web.LoginRequest;
import com.interview.auth.web.RegisterRequest;
import com.interview.platform.common.exception.BusinessException;
import com.interview.platform.common.exception.ResourceNotFoundException;
import com.interview.platform.common.security.JwtClaims;
import com.interview.platform.common.security.JwtTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService")
class AuthServiceTest {

    @Mock UserAccountRepository userAccountRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock AuthenticationManager authenticationManager;
    @Mock JwtTokenService jwtTokenService;

    @InjectMocks AuthService authService;

    private UserAccount aliceAccount;

    @BeforeEach
    void setUp() {
        aliceAccount = new UserAccount();
        aliceAccount.setId(1L);
        aliceAccount.setEmail("alice@example.com");
        aliceAccount.setFullName("Alice Smith");
        aliceAccount.setPasswordHash("$2a$10$hashedpassword");
        aliceAccount.setRoles(Set.of(Role.CUSTOMER));
    }

    // ------------------------------------------------------------------ //
    //  register
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("register")
    class Register {

        @Test
        @DisplayName("creates account, hashes password, and returns JWT")
        void happyPath() {
            RegisterRequest req = new RegisterRequest("alice@example.com", "Alice Smith", "Password1!");
            when(userAccountRepository.existsByEmail("alice@example.com")).thenReturn(false);
            when(passwordEncoder.encode("Password1!")).thenReturn("$2a$10$hashed");
            when(userAccountRepository.save(any(UserAccount.class))).thenReturn(aliceAccount);
            when(jwtTokenService.generateToken(any(JwtClaims.class))).thenReturn("signed-jwt");

            AuthResponse response = authService.register(req);

            assertThat(response.userId()).isEqualTo(1L);
            assertThat(response.email()).isEqualTo("alice@example.com");
            assertThat(response.fullName()).isEqualTo("Alice Smith");
            assertThat(response.roles()).contains("CUSTOMER");
            assertThat(response.accessToken()).isEqualTo("signed-jwt");
        }

        @Test
        @DisplayName("saves account with encoded password (never raw)")
        void passwordIsHashed() {
            RegisterRequest req = new RegisterRequest("alice@example.com", "Alice Smith", "Password1!");
            when(userAccountRepository.existsByEmail(anyString())).thenReturn(false);
            when(passwordEncoder.encode("Password1!")).thenReturn("$2a$10$hashed");
            when(userAccountRepository.save(any(UserAccount.class))).thenReturn(aliceAccount);
            when(jwtTokenService.generateToken(any())).thenReturn("jwt");

            authService.register(req);

            ArgumentCaptor<UserAccount> captor = ArgumentCaptor.forClass(UserAccount.class);
            verify(userAccountRepository).save(captor.capture());
            assertThat(captor.getValue().getPasswordHash()).isEqualTo("$2a$10$hashed");
            assertThat(captor.getValue().getPasswordHash()).doesNotContain("Password1!");
        }

        @Test
        @DisplayName("assigns CUSTOMER role by default")
        void defaultRoleIsCustomer() {
            RegisterRequest req = new RegisterRequest("alice@example.com", "Alice Smith", "Password1!");
            when(userAccountRepository.existsByEmail(anyString())).thenReturn(false);
            when(passwordEncoder.encode(anyString())).thenReturn("hash");
            when(userAccountRepository.save(any(UserAccount.class))).thenReturn(aliceAccount);
            when(jwtTokenService.generateToken(any())).thenReturn("jwt");

            AuthResponse response = authService.register(req);

            assertThat(response.roles()).containsExactly("CUSTOMER");
        }

        @Test
        @DisplayName("throws BusinessException when email is already registered")
        void duplicateEmailThrows() {
            RegisterRequest req = new RegisterRequest("alice@example.com", "Alice Smith", "Password1!");
            when(userAccountRepository.existsByEmail("alice@example.com")).thenReturn(true);

            assertThatThrownBy(() -> authService.register(req))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("Email already registered");

            verify(userAccountRepository, never()).save(any());
        }

        @Test
        @DisplayName("never calls save when email check fails")
        void noSaveOnDuplicateEmail() {
            when(userAccountRepository.existsByEmail(anyString())).thenReturn(true);

            assertThatThrownBy(() -> authService.register(
                    new RegisterRequest("dup@example.com", "Dup User", "Password1!")))
                    .isInstanceOf(BusinessException.class);

            verifyNoMoreInteractions(passwordEncoder);
            verify(userAccountRepository, never()).save(any());
        }
    }

    // ------------------------------------------------------------------ //
    //  login
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("login")
    class Login {

        @Test
        @DisplayName("authenticates and returns token for valid credentials")
        void happyPath() {
            LoginRequest req = new LoginRequest("alice@example.com", "Password1!");
            when(userAccountRepository.findByEmail("alice@example.com"))
                    .thenReturn(Optional.of(aliceAccount));
            when(jwtTokenService.generateToken(any(JwtClaims.class))).thenReturn("signed-jwt");

            AuthResponse response = authService.login(req);

            assertThat(response.email()).isEqualTo("alice@example.com");
            assertThat(response.accessToken()).isEqualTo("signed-jwt");
            verify(authenticationManager).authenticate(
                    argThat(auth -> auth instanceof UsernamePasswordAuthenticationToken
                            && auth.getPrincipal().equals("alice@example.com")));
        }

        @Test
        @DisplayName("propagates BadCredentialsException from AuthenticationManager")
        void badCredentialsPropagate() {
            LoginRequest req = new LoginRequest("alice@example.com", "wrong-password");
            doThrow(new BadCredentialsException("Bad credentials"))
                    .when(authenticationManager).authenticate(any());

            assertThatThrownBy(() -> authService.login(req))
                    .isInstanceOf(BadCredentialsException.class)
                    .hasMessage("Bad credentials");
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when user not found after auth passes")
        void userNotFoundAfterAuth() {
            LoginRequest req = new LoginRequest("ghost@example.com", "Password1!");
            when(userAccountRepository.findByEmail("ghost@example.com"))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.login(req))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("User not found");
        }
    }

    // ------------------------------------------------------------------ //
    //  me
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("me")
    class Me {

        @Test
        @DisplayName("returns user info with null token")
        void returnsUserWithoutToken() {
            when(userAccountRepository.findByEmail("alice@example.com"))
                    .thenReturn(Optional.of(aliceAccount));

            AuthResponse response = authService.me("alice@example.com");

            assertThat(response.email()).isEqualTo("alice@example.com");
            assertThat(response.fullName()).isEqualTo("Alice Smith");
            assertThat(response.accessToken()).isNull();
        }

        @Test
        @DisplayName("throws ResourceNotFoundException for unknown email")
        void unknownEmailThrows() {
            when(userAccountRepository.findByEmail("nobody@example.com"))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.me("nobody@example.com"))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("User not found");
        }

        @Test
        @DisplayName("never generates JWT for /me endpoint")
        void doesNotGenerateToken() {
            when(userAccountRepository.findByEmail(anyString()))
                    .thenReturn(Optional.of(aliceAccount));

            authService.me("alice@example.com");

            verifyNoInteractions(jwtTokenService);
        }
    }
}
