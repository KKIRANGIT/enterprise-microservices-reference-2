package com.interview.order.repository;

import com.interview.order.domain.OrderOutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderOutboxEventRepository extends JpaRepository<OrderOutboxEvent, Long> {
    List<OrderOutboxEvent> findTop20ByPublishedFalseOrderByCreatedAtAsc();
}
