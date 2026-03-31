package com.interview.auth.web;

import java.util.List;

public record AuthResponse(
        Long userId,
        String email,
        String fullName,
        List<String> roles,
        String accessToken
) {
}
