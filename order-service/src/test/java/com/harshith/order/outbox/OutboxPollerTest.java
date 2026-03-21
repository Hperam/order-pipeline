package com.harshith.order.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.harshith.order.kafka.EventPublisher;
import com.harshith.order.model.OutboxEvent;
import com.harshith.order.model.OutboxStatus;
import com.harshith.order.repository.OutboxEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxPollerTest {

    @Mock OutboxEventRepository outboxRepo;
    @Mock EventPublisher publisher;

    @Test
    void marksPublishedOnSuccess() {
        OutboxEvent event = new OutboxEvent("agg-1", "order.created", "{\"orderId\":\"1\"}");
        when(outboxRepo.findByStatus(OutboxStatus.PENDING)).thenReturn(List.of(event));
        when(outboxRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        doNothing().when(publisher).publish(any(), any(), any());

        OutboxPoller poller = new OutboxPoller(outboxRepo, publisher, new ObjectMapper());
        poller.poll();

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
    }

    @Test
    void incrementsRetryOnFailure() {
        OutboxEvent event = new OutboxEvent("agg-2", "order.created", "{\"orderId\":\"2\"}");
        when(outboxRepo.findByStatus(OutboxStatus.PENDING)).thenReturn(List.of(event));
        when(outboxRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        doThrow(new RuntimeException("Kafka unavailable")).when(publisher).publish(any(), any(), any());

        OutboxPoller poller = new OutboxPoller(outboxRepo, publisher, new ObjectMapper());
        poller.poll();

        assertThat(event.getRetryCount()).isEqualTo(1);
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PENDING);
    }

    @Test
    void marksFailedAfterMaxRetries() {
        OutboxEvent event = new OutboxEvent("agg-3", "order.created", "{\"orderId\":\"3\"}");
        // Simulate already at 2 retries
        event.incrementRetry();
        event.incrementRetry();
        when(outboxRepo.findByStatus(OutboxStatus.PENDING)).thenReturn(List.of(event));
        when(outboxRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        doThrow(new RuntimeException("Kafka down")).when(publisher).publish(any(), any(), any());

        OutboxPoller poller = new OutboxPoller(outboxRepo, publisher, new ObjectMapper());
        poller.poll();

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.FAILED);
    }
}
