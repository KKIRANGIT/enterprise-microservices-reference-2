package com.interview.customer.service;

import com.interview.customer.domain.CustomerProfile;
import com.interview.customer.repository.CustomerProfileRepository;
import com.interview.customer.web.CustomerProfileRequest;
import com.interview.customer.web.CustomerProfileResponse;
import com.interview.platform.common.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerProfileService {

    private final CustomerProfileRepository repository;

    public CustomerProfileService(CustomerProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public CustomerProfileResponse upsert(CustomerProfileRequest request) {
        CustomerProfile profile = repository.findByAuthUserId(request.authUserId()).orElseGet(CustomerProfile::new);
        profile.setAuthUserId(request.authUserId());
        profile.setEmail(request.email());
        profile.setFullName(request.fullName());
        profile.setPhone(request.phone());
        CustomerProfile saved = repository.save(profile);
        return map(saved);
    }

    public CustomerProfileResponse getByEmail(String email) {
        return repository.findByEmail(email).map(this::map)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found for email: " + email));
    }

    private CustomerProfileResponse map(CustomerProfile profile) {
        return new CustomerProfileResponse(profile.getId(), profile.getAuthUserId(), profile.getEmail(), profile.getFullName(), profile.getPhone());
    }
}
