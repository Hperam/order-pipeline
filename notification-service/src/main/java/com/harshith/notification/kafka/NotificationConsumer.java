package com.harshith.notification.kafka;

import com.harshith.events.*;
import com.harshith.notification.model.Notification;
import com.harshith.notification.model.NotificationChannel;
import com.harshith.notification.model.NotificationType;
import com.harshith.notification.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class NotificationConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationConsumer.class);

    private final NotificationRepository notificationRepo;

    public NotificationConsumer(NotificationRepository notificationRepo) {
        this.notificationRepo = notificationRepo;
    }

    @KafkaListener(topics = KafkaTopics.ORDER_CREATED, groupId = "notification-service")
    public void onOrderCreated(OrderCreatedEvent event) {
        String msg = String.format("Your order %s has been placed. Total: %s", event.orderId(), event.totalAmount());
        persist(event.customerId(), NotificationType.ORDER_CREATED, msg);
    }

    @KafkaListener(topics = KafkaTopics.ORDER_CONFIRMED, groupId = "notification-service")
    public void onOrderConfirmed(OrderConfirmedEvent event) {
        String msg = String.format("Your order %s has been confirmed and is being processed.", event.orderId());
        persist(event.orderId(), NotificationType.ORDER_CONFIRMED, msg);
    }

    @KafkaListener(topics = KafkaTopics.ORDER_CANCELLED, groupId = "notification-service")
    public void onOrderCancelled(OrderCancelledEvent event) {
        String msg = String.format("Your order %s has been cancelled. Reason: %s", event.orderId(), event.reason());
        persist(event.orderId(), NotificationType.ORDER_CANCELLED, msg);
    }

    @KafkaListener(topics = KafkaTopics.INVENTORY_FAILED, groupId = "notification-service")
    public void onInventoryFailed(InventoryFailedEvent event) {
        String msg = String.format("Sorry, your order %s could not be fulfilled: %s", event.orderId(), event.reason());
        persist(event.orderId(), NotificationType.INVENTORY_FAILED, msg);
    }

    private void persist(String recipientId, NotificationType type, String message) {
        Notification notification = new Notification(recipientId, type, message, NotificationChannel.EMAIL);
        notificationRepo.save(notification);
        log.info("[{}] Notification sent to {}: {}", type, recipientId, message);
    }
}
