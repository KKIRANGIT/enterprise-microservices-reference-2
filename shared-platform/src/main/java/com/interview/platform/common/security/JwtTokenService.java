package com.interview.platform.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

public class JwtTokenService {

    private final SecretKey signingKey;
    private final Duration accessTokenTtl;

    public JwtTokenService(String secret, Duration accessTokenTtl) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenTtl = accessTokenTtl;
    }

    public String generateToken(JwtClaims claims) {
        Instant now = Instant.now();

        return Jwts.builder()
                .subject(claims.subject())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTokenTtl)))
                .claims(Map.of(
                        "email", claims.email(),
                        "roles", claims.roles()
                ))
                .signWith(signingKey)
                .compact();
    }

    @SuppressWarnings("unchecked")
    public JwtClaims parse(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        return new JwtClaims(
                claims.getSubject(),
                claims.get("email", String.class),
                (List<String>) claims.get("roles", List.class)
        );
    }
}
