package com.interview.notification.service;

import io.awspring.cloud.sqs.operations.SqsTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotificationArchiverService")
class NotificationArchiverServiceTest {

    @Mock S3Client s3Client;
    @Mock SqsTemplate sqsTemplate;

    // Constructor injection via @InjectMocks doesn't support @Value fields,
    // so we construct the service manually.
    private NotificationArchiverService archiverService;

    private static final String BUCKET     = "order-events-bucket";
    private static final String QUEUE_NAME = "order-notifications-queue";

    @BeforeEach
    void setUp() {
        archiverService = new NotificationArchiverService(s3Client, sqsTemplate, BUCKET, QUEUE_NAME);
    }

    // ------------------------------------------------------------------ //
    //  consume
    // ------------------------------------------------------------------ //

    @Nested
    @DisplayName("consume")
    class Consume {

        private static final String SAMPLE_PAYLOAD =
                "{\"orderId\":1,\"customerEmail\":\"alice@example.com\",\"status\":\"CREATED\"}";

        @Test
        @DisplayName("archives the payload to S3 with orders/ prefix and .json suffix")
        void archivesToS3WithCorrectKeyFormat() {
            archiverService.consume(SAMPLE_PAYLOAD);

            @SuppressWarnings("unchecked")
            ArgumentCaptor<Consumer<PutObjectRequest.Builder>> builderCaptor =
                    ArgumentCaptor.forClass(Consumer.class);
            verify(s3Client).putObject(builderCaptor.capture(), any(RequestBody.class));

            // Apply the captured builder consumer to a real builder to inspect the request
            PutObjectRequest.Builder builder = PutObjectRequest.builder();
            builderCaptor.getValue().accept(builder);
            PutObjectRequest request = builder.build();

            assertThat(request.bucket()).isEqualTo(BUCKET);
            assertThat(request.key()).startsWith("orders/");
            assertThat(request.key()).endsWith(".json");
            assertThat(request.contentType()).isEqualTo("application/json");
        }

        @Test
        @DisplayName("S3 key is unique across two consecutive calls (uses timestamp)")
        void s3KeyIsUniquePerCall() throws InterruptedException {
            // Capture two separate calls
            @SuppressWarnings("unchecked")
            ArgumentCaptor<Consumer<PutObjectRequest.Builder>> captor =
                    ArgumentCaptor.forClass(Consumer.class);

            archiverService.consume(SAMPLE_PAYLOAD);
            Thread.sleep(2); // ensure different millis
            archiverService.consume(SAMPLE_PAYLOAD);

            verify(s3Client, times(2)).putObject(captor.capture(), any(RequestBody.class));

            PutObjectRequest.Builder b1 = PutObjectRequest.builder();
            PutObjectRequest.Builder b2 = PutObjectRequest.builder();
            captor.getAllValues().get(0).accept(b1);
            captor.getAllValues().get(1).accept(b2);

            assertThat(b1.build().key()).isNotEqualTo(b2.build().key());
        }

        @Test
        @DisplayName("forwards the payload to the configured SQS queue")
        void forwardsToSqsQueue() {
            archiverService.consume(SAMPLE_PAYLOAD);

            verify(sqsTemplate).send(eq(QUEUE_NAME), eq(SAMPLE_PAYLOAD));
        }

        @Test
        @DisplayName("sends to SQS with the exact payload string (no modification)")
        void sqsPayloadIsUnmodified() {
            String json = "{\"orderId\":99}";
            archiverService.consume(json);

            ArgumentCaptor<String> payloadCaptor = ArgumentCaptor.forClass(String.class);
            verify(sqsTemplate).send(anyString(), payloadCaptor.capture());
            assertThat(payloadCaptor.getValue()).isEqualTo(json);
        }

        @Test
        @DisplayName("calls both S3 and SQS once per consumed message")
        void callsBothExternalServicesOnce() {
            archiverService.consume(SAMPLE_PAYLOAD);

            verify(s3Client, times(1)).putObject(any(Consumer.class), any(RequestBody.class));
            verify(sqsTemplate, times(1)).send(anyString(), anyString());
        }

        @Test
        @DisplayName("propagates S3 exception without calling SQS (fail-fast)")
        void propagatesS3Exception() {
            when(s3Client.putObject(any(Consumer.class), any(RequestBody.class)))
                    .thenThrow(new RuntimeException("S3 unavailable"));

            assertThatThrownBy(() -> archiverService.consume(SAMPLE_PAYLOAD))
                    .isInstanceOf(RuntimeException.class)
                    .hasMessageContaining("S3 unavailable");

            verifyNoInteractions(sqsTemplate);
        }

        @Test
        @DisplayName("handles an empty payload string gracefully (no exception)")
        void handlesEmptyPayload() {
            archiverService.consume("");

            verify(s3Client).putObject(any(Consumer.class), any(RequestBody.class));
            verify(sqsTemplate).send(eq(QUEUE_NAME), eq(""));
        }
    }
}
