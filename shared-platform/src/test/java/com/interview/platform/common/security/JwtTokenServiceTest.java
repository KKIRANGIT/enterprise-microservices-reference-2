package com.interview.platform.common.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("JwtTokenService")
class JwtTokenServiceTest {

    // Must be >= 32 bytes for HMAC-SHA256
    private static final String SECRET = "test-secret-key-that-is-at-least-32-bytes-long!!";

    private JwtTokenService jwtTokenService;

    @BeforeEach
    void setUp() {
        jwtTokenService = new JwtTokenService(SECRET, Duration.ofHours(1));
    }

    @Nested
    @DisplayName("generateToken")
    class GenerateToken {

        @Test
        @DisplayName("returns a non-blank three-part JWT string")
        void returnsWellFormedJwt() {
            JwtClaims claims = new JwtClaims("42", "alice@example.com", List.of("CUSTOMER"));

            String token = jwtTokenService.generateToken(claims);

            assertThat(token).isNotBlank();
            assertThat(token.split("\\.")).hasSize(3);
        }

        @Test
        @DisplayName("encodes all provided claims into the token")
        void encodesAllClaims() {
            JwtClaims claims = new JwtClaims("99", "bob@example.com", List.of("ADMIN", "CUSTOMER"));

            String token = jwtTokenService.generateToken(claims);
            JwtClaims parsed = jwtTokenService.parse(token);

            assertThat(parsed.subject()).isEqualTo("99");
            assertThat(parsed.email()).isEqualTo("bob@example.com");
            assertThat(parsed.roles()).containsExactlyInAnyOrder("ADMIN", "CUSTOMER");
        }

        @Test
        @DisplayName("different subjects produce different tokens")
        void differentSubjectsProduceDifferentTokens() {
            String token1 = jwtTokenService.generateToken(
                    new JwtClaims("1", "a@example.com", List.of("CUSTOMER")));
            String token2 = jwtTokenService.generateToken(
                    new JwtClaims("2", "b@example.com", List.of("CUSTOMER")));

            assertThat(token1).isNotEqualTo(token2);
        }
    }

    @Nested
    @DisplayName("parse")
    class Parse {

        @Test
        @DisplayName("round-trips subject, email, and roles correctly")
        void roundTripsAllFields() {
            JwtClaims original = new JwtClaims("7", "carol@example.com", List.of("CUSTOMER"));
            String token = jwtTokenService.generateToken(original);

            JwtClaims parsed = jwtTokenService.parse(token);

            assertThat(parsed.subject()).isEqualTo("7");
            assertThat(parsed.email()).isEqualTo("carol@example.com");
            assertThat(parsed.roles()).containsExactly("CUSTOMER");
        }

        @Test
        @DisplayName("throws when token is expired")
        void throwsOnExpiredToken() throws InterruptedException {
            JwtTokenService shortLived = new JwtTokenService(SECRET, Duration.ofMillis(1));
            String token = shortLived.generateToken(
                    new JwtClaims("1", "x@x.com", List.of("CUSTOMER")));

            Thread.sleep(50); // ensure expiry

            assertThatThrownBy(() -> jwtTokenService.parse(token))
                    .isInstanceOf(ExpiredJwtException.class);
        }

        @Test
        @DisplayName("throws when token signature has been tampered")
        void throwsOnTamperedSignature() {
            String token = jwtTokenService.generateToken(
                    new JwtClaims("1", "x@x.com", List.of("CUSTOMER")));
            // Corrupt the last 4 characters of the signature segment
            String tampered = token.substring(0, token.length() - 4) + "XXXX";

            assertThatThrownBy(() -> jwtTokenService.parse(tampered))
                    .isInstanceOf(SignatureException.class);
        }

        @Test
        @DisplayName("throws when token is signed with a different secret")
        void throwsOnWrongSecret() {
            JwtTokenService otherService = new JwtTokenService(
                    "completely-different-secret-key-minimum-32-bytes!!", Duration.ofHours(1));
            String foreignToken = otherService.generateToken(
                    new JwtClaims("1", "x@x.com", List.of("CUSTOMER")));

            assertThatThrownBy(() -> jwtTokenService.parse(foreignToken))
                    .isInstanceOf(SignatureException.class);
        }

        @Test
        @DisplayName("throws on a completely invalid token string")
        void throwsOnGarbage() {
            assertThatThrownBy(() -> jwtTokenService.parse("not.a.jwt"))
                    .isInstanceOf(Exception.class);
        }
    }
}
