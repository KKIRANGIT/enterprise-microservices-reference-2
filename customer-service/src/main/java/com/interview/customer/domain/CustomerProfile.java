package com.interview.customer.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "customer_profiles")
public class CustomerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="auth_user_id", nullable = false, unique = true)
    private Long authUserId;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name="full_name", nullable = false)
    private String fullName;

    private String phone;

    @Column(name="created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();
}
