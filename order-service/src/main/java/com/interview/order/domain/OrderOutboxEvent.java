package com.interview.order.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "order_outbox_events")
public class OrderOutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="aggregate_id", nullable = false)
    private Long aggregateId;

    @Column(name="event_type", nullable = false, length = 80)
    private String eventType;

    @Lob
    @Column(name="payload_json", nullable = false)
    private String payloadJson;

    @Column(name="published", nullable = false)
    private boolean published = false;

    @Column(name="created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();
}
