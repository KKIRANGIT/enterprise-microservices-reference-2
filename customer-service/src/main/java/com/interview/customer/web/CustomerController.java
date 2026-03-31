package com.interview.customer.web;

import com.interview.customer.service.CustomerProfileService;
import com.interview.platform.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerProfileService service;

    public CustomerController(CustomerProfileService service) {
        this.service = service;
    }

    @PutMapping("/profile")
    public ApiResponse<CustomerProfileResponse> upsert(@Valid @RequestBody CustomerProfileRequest request) {
        return ApiResponse.ok("Customer profile saved", service.upsert(request));
    }

    @GetMapping("/me")
    public ApiResponse<CustomerProfileResponse> getMe(@RequestHeader("X-User-Email") String email) {
        return ApiResponse.ok("Customer profile fetched", service.getByEmail(email));
    }
}
