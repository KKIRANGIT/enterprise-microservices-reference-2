package com.interview.order.service;

import com.interview.order.domain.OrderOutboxEvent;
import com.interview.order.repository.OrderOutboxEventRepository;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class OrderOutboxPublisher {

    private final OrderOutboxEventRepository repository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public OrderOutboxPublisher(OrderOutboxEventRepository repository, KafkaTemplate<String, String> kafkaTemplate) {
        this.repository = repository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Transactional
    @Scheduled(fixedDelay = 5000)
    public void publishPendingEvents() {
        for (OrderOutboxEvent event : repository.findTop20ByPublishedFalseOrderByCreatedAtAsc()) {
            kafkaTemplate.send("orders.created", String.valueOf(event.getAggregateId()), event.getPayloadJson());
            event.setPublished(true);
        }
    }
}
