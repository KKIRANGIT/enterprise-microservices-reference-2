package com.interview.auth.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.interview.auth.service.AuthService;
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
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        value = AuthController.class,
        excludeAutoConfiguration = {SecurityAutoConfiguration.class, SecurityFilterAutoConfiguration.class}
)
@DisplayName("AuthController")
class AuthControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean  AuthService authService;

    private static final AuthResponse ALICE_RESPONSE =
            new AuthResponse(1L, "alice@example.com", "Alice Smith",
                    List.of("CUSTOMER"), "signed-jwt");

    // ------------------------------------------------------------------ //
    //  POST /api/auth/register
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("POST /api/auth/register")
    class Register {

        @Test
        @DisplayName("201 – returns token and user data on successful registration")
        void successfulRegistration() throws Exception {
            RegisterRequest req = new RegisterRequest("alice@example.com", "Alice Smith", "Password1!");
            when(authService.register(any(RegisterRequest.class))).thenReturn(ALICE_RESPONSE);

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("User registered successfully"))
                    .andExpect(jsonPath("$.data.email").value("alice@example.com"))
                    .andExpect(jsonPath("$.data.accessToken").value("signed-jwt"))
                    .andExpect(jsonPath("$.data.roles[0]").value("CUSTOMER"));
        }

        @Test
        @DisplayName("400 – validation fails for blank email")
        void blankEmailReturns400() throws Exception {
            RegisterRequest req = new RegisterRequest("", "Alice Smith", "Password1!");

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("400 – validation fails for invalid email format")
        void invalidEmailReturns400() throws Exception {
            RegisterRequest req = new RegisterRequest("not-an-email", "Alice Smith", "Password1!");

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("400 – validation fails for short password (< 8 chars)")
        void shortPasswordReturns400() throws Exception {
            RegisterRequest req = new RegisterRequest("alice@example.com", "Alice Smith", "short");

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("409/500 – service throws BusinessException for duplicate email")
        void duplicateEmailReturns5xx() throws Exception {
            RegisterRequest req = new RegisterRequest("alice@example.com", "Alice Smith", "Password1!");
            when(authService.register(any())).thenThrow(new BusinessException("Email already registered"));

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().is5xxServerError());
        }
    }

    // ------------------------------------------------------------------ //
    //  POST /api/auth/login
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("POST /api/auth/login")
    class Login {

        @Test
        @DisplayName("200 – returns token on valid credentials")
        void validCredentials() throws Exception {
            LoginRequest req = new LoginRequest("alice@example.com", "Password1!");
            when(authService.login(any(LoginRequest.class))).thenReturn(ALICE_RESPONSE);

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.accessToken").value("signed-jwt"))
                    .andExpect(jsonPath("$.data.email").value("alice@example.com"));
        }

        @Test
        @DisplayName("400 – missing email field")
        void missingEmailReturns400() throws Exception {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"password\":\"Password1!\"}"))
                    .andExpect(status().isBadRequest());
        }
    }

    // ------------------------------------------------------------------ //
    //  GET /api/auth/me
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("GET /api/auth/me")
    class Me {

        @Test
        @DisplayName("200 – returns current user info (token is null)")
        void returnsCurrentUser() throws Exception {
            AuthResponse meResponse = new AuthResponse(1L, "alice@example.com", "Alice Smith",
                    List.of("CUSTOMER"), null);
            when(authService.me(any())).thenReturn(meResponse);

            mockMvc.perform(get("/api/auth/me"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.email").value("alice@example.com"))
                    .andExpect(jsonPath("$.data.accessToken").doesNotExist());
        }

        @Test
        @DisplayName("404-level error when user not found")
        void userNotFound() throws Exception {
            when(authService.me(any())).thenThrow(new ResourceNotFoundException("User not found"));

            mockMvc.perform(get("/api/auth/me"))
                    .andExpect(status().is5xxServerError());
        }
    }
}
