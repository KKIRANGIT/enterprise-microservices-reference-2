package com.interview.notification.service;

import com.interview.platform.common.event.OrderCreatedEvent;
import io.awspring.cloud.sqs.operations.SqsTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;

@Service
public class NotificationArchiverService {

    private final S3Client s3Client;
    private final SqsTemplate sqsTemplate;
    private final String bucket;
    private final String queueName;

    public NotificationArchiverService(S3Client s3Client,
                                       SqsTemplate sqsTemplate,
                                       @Value("${app.aws.bucket}") String bucket,
                                       @Value("${app.aws.queue-name}") String queueName) {
        this.s3Client = s3Client;
        this.sqsTemplate = sqsTemplate;
        this.bucket = bucket;
        this.queueName = queueName;
    }

    @KafkaListener(topics = "orders.created", groupId = "notification-service")
    public void consume(String payload) {
        // Archive the event payload in S3 so the project shows object storage integration.
        String key = "orders/" + System.currentTimeMillis() + ".json";
        s3Client.putObject(builder -> builder.bucket(bucket).key(key).contentType("application/json"),
                RequestBody.fromString(payload));

        // Forward a message to SQS to represent downstream notification orchestration.
        sqsTemplate.send(queueName, payload);
    }
}
