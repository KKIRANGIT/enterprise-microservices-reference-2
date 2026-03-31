package com.interview.platform.common.security;

import java.util.List;

public record JwtClaims(
        String subject,
        String email,
        List<String> roles
) {
}
