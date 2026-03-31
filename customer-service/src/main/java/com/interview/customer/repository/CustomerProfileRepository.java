package com.interview.customer.repository;

import com.interview.customer.domain.CustomerProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CustomerProfileRepository extends JpaRepository<CustomerProfile, Long> {
    Optional<CustomerProfile> findByEmail(String email);
    Optional<CustomerProfile> findByAuthUserId(Long authUserId);
}
