package com.interview.catalog.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable=false, unique=true, length = 60)
    private String sku;

    @Column(nullable=false, length = 150)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable=false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(nullable=false)
    private boolean active = true;

    @Column(name="created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();
}
