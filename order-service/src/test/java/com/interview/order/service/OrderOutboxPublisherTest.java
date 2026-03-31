package com.interview.order.service;

import com.interview.order.domain.OrderOutboxEvent;
import com.interview.order.repository.OrderOutboxEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderOutboxPublisher")
class OrderOutboxPublisherTest {

    @Mock OrderOutboxEventRepository repository;
    @Mock KafkaTemplate<String, String> kafkaTemplate;

    @InjectMocks OrderOutboxPublisher publisher;

    // ------------------------------------------------------------------ //
    //  publishPendingEvents
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("publishPendingEvents")
    class PublishPendingEvents {

        @Test
        @DisplayName("sends each unpublished event to the 'orders.created' Kafka topic")
        void sendsEachEventToKafka() {
            OrderOutboxEvent e1 = unpublishedEvent(1L, "{\"orderId\":1}");
            OrderOutboxEvent e2 = unpublishedEvent(2L, "{\"orderId\":2}");
            when(repository.findTop20ByPublishedFalseOrderByCreatedAtAsc())
                    .thenReturn(List.of(e1, e2));

            publisher.publishPendingEvents();

            verify(kafkaTemplate).send("orders.created", "1", "{\"orderId\":1}");
            verify(kafkaTemplate).send("orders.created", "2", "{\"orderId\":2}");
        }

        @Test
        @DisplayName("marks each event as published after sending")
        void marksEventsAsPublished() {
            OrderOutboxEvent event = unpublishedEvent(3L, "{\"orderId\":3}");
            when(repository.findTop20ByPublishedFalseOrderByCreatedAtAsc())
                    .thenReturn(List.of(event));

            publisher.publishPendingEvents();

            assertThat(event.isPublished()).isTrue();
        }

        @Test
        @DisplayName("does not call Kafka when there are no pending events")
        void noPendingEventsNoKafkaCall() {
            when(repository.findTop20ByPublishedFalseOrderByCreatedAtAsc())
                    .thenReturn(Collections.emptyList());

            publisher.publishPendingEvents();

            verifyNoInteractions(kafkaTemplate);
        }

        @Test
        @DisplayName("uses aggregateId (as string) as the Kafka message key")
        void usesAggregateIdAsKey() {
            OrderOutboxEvent event = unpublishedEvent(42L, "{\"orderId\":42}");
            when(repository.findTop20ByPublishedFalseOrderByCreatedAtAsc())
                    .thenReturn(List.of(event));

            publisher.publishPendingEvents();

            verify(kafkaTemplate).send(anyString(), eq("42"), anyString());
        }

        @Test
        @DisplayName("publishes payload JSON verbatim as the Kafka message value")
        void publishesPayloadAsValue() {
            String json = "{\"orderId\":99,\"status\":\"CREATED\"}";
            OrderOutboxEvent event = unpublishedEvent(99L, json);
            when(repository.findTop20ByPublishedFalseOrderByCreatedAtAsc())
                    .thenReturn(List.of(event));

            publisher.publishPendingEvents();

            ArgumentCaptor<String> payloadCaptor = ArgumentCaptor.forClass(String.class);
            verify(kafkaTemplate).send(anyString(), anyString(), payloadCaptor.capture());
            assertThat(payloadCaptor.getValue()).isEqualTo(json);
        }

        @Test
        @DisplayName("processes up to 20 events in one invocation (batch limit)")
        void processesBatchOf20() {
            List<OrderOutboxEvent> batch = java.util.stream.LongStream.rangeClosed(1, 20)
                    .mapToObj(i -> unpublishedEvent(i, "{\"orderId\":" + i + "}"))
                    .toList();
            when(repository.findTop20ByPublishedFalseOrderByCreatedAtAsc()).thenReturn(batch);

            publisher.publishPendingEvents();

            verify(kafkaTemplate, times(20)).send(anyString(), anyString(), anyString());
            batch.forEach(e -> assertThat(e.isPublished()).isTrue());
        }
    }

    // ------------------------------------------------------------------ //
    //  helper
    // ------------------------------------------------------------------ //

    private OrderOutboxEvent unpublishedEvent(Long aggregateId, String payload) {
        OrderOutboxEvent event = new OrderOutboxEvent();
        event.setId(aggregateId);
        event.setAggregateId(aggregateId);
        event.setEventType("OrderCreated");
        event.setPayloadJson(payload);
        event.setPublished(false);
        event.setCreatedAt(OffsetDateTime.now());
        return event;
    }
}
