package com.interview.customer.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CustomerProfileRequest(
        @NotNull Long authUserId,
        @Email @NotBlank String email,
        @NotBlank String fullName,
        String phone
) {
}
