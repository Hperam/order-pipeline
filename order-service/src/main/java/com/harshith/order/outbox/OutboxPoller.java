package com.harshith.order.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.harshith.order.kafka.EventPublisher;
import com.harshith.order.model.OutboxEvent;
import com.harshith.order.model.OutboxStatus;
import com.harshith.order.repository.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class OutboxPoller {

    private static final Logger log = LoggerFactory.getLogger(OutboxPoller.class);
    private static final int MAX_RETRIES = 3;

    private final OutboxEventRepository outboxRepo;
    private final EventPublisher publisher;
    private final ObjectMapper objectMapper;

    public OutboxPoller(OutboxEventRepository outboxRepo, EventPublisher publisher, ObjectMapper objectMapper) {
        this.outboxRepo = outboxRepo;
        this.publisher = publisher;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedDelay = 1000)
    @Transactional
    public void poll() {
        List<OutboxEvent> pending = outboxRepo.findByStatus(OutboxStatus.PENDING);
        for (OutboxEvent event : pending) {
            try {
                Object payload = objectMapper.readValue(event.getPayload(), Object.class);
                publisher.publish(event.getEventType(), event.getAggregateId(), payload);
                event.markPublished();
                outboxRepo.save(event);
            } catch (Exception e) {
                log.error("Failed to publish outbox event {}: {}", event.getId(), e.getMessage());
                event.incrementRetry();
                if (event.getRetryCount() >= MAX_RETRIES) {
                    event.markFailed();
                    log.error("Outbox event {} permanently failed after {} retries", event.getId(), MAX_RETRIES);
                }
                outboxRepo.save(event);
            }
        }
    }
}
