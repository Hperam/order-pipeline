package com.harshith.notification;

import com.harshith.events.*;
import com.harshith.notification.kafka.NotificationConsumer;
import com.harshith.notification.model.Notification;
import com.harshith.notification.model.NotificationType;
import com.harshith.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationConsumerTest {

    @Mock NotificationRepository notificationRepo;

    @Test
    void onOrderCreated_persistsNotification() {
        when(notificationRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        NotificationConsumer consumer = new NotificationConsumer(notificationRepo);

        consumer.onOrderCreated(new OrderCreatedEvent(
                "order-1", "customer-1", List.of(), new BigDecimal("50.00"), Instant.now()));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepo).save(captor.capture());
        assertThat(captor.getValue().getType()).isEqualTo(NotificationType.ORDER_CREATED);
        assertThat(captor.getValue().getRecipientId()).isEqualTo("customer-1");
    }

    @Test
    void onOrderCancelled_persistsNotificationWithReason() {
        when(notificationRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        NotificationConsumer consumer = new NotificationConsumer(notificationRepo);

        consumer.onOrderCancelled(new OrderCancelledEvent("order-2", "Out of stock", Instant.now()));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepo).save(captor.capture());
        assertThat(captor.getValue().getType()).isEqualTo(NotificationType.ORDER_CANCELLED);
        assertThat(captor.getValue().getMessage()).contains("Out of stock");
    }

    @Test
    void onInventoryFailed_persistsFailureNotification() {
        when(notificationRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        NotificationConsumer consumer = new NotificationConsumer(notificationRepo);

        consumer.onInventoryFailed(new InventoryFailedEvent("order-3", "Insufficient stock", Instant.now()));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepo).save(captor.capture());
        assertThat(captor.getValue().getType()).isEqualTo(NotificationType.INVENTORY_FAILED);
    }
}
