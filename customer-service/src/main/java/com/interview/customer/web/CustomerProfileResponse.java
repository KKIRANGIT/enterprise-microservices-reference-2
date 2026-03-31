package com.interview.customer.web;

public record CustomerProfileResponse(
        Long id,
        Long authUserId,
        String email,
        String fullName,
        String phone
) {
}
