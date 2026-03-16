package com.harshith.inventory.kafka;

import com.harshith.events.*;
import com.harshith.inventory.model.Product;
import com.harshith.inventory.model.Reservation;
import com.harshith.inventory.repository.ProductRepository;
import com.harshith.inventory.repository.ReservationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Component
public class OrderEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderEventConsumer.class);

    private final ProductRepository productRepo;
    private final ReservationRepository reservationRepo;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public OrderEventConsumer(ProductRepository productRepo,
                              ReservationRepository reservationRepo,
                              KafkaTemplate<String, Object> kafkaTemplate) {
        this.productRepo = productRepo;
        this.reservationRepo = reservationRepo;
        this.kafkaTemplate = kafkaTemplate;
    }

    @KafkaListener(topics = KafkaTopics.ORDER_CREATED, groupId = "inventory-service")
    @Transactional
    public void onOrderCreated(OrderCreatedEvent event) {
        // Idempotency check
        if (reservationRepo.existsByOrderId(event.orderId())) {
            log.info("Order {} already processed, skipping", event.orderId());
            return;
        }

        List<Map.Entry<Product, OrderItem>> productItemPairs = new ArrayList<>();
        for (OrderItem item : event.items()) {
            Optional<Product> productOpt = productRepo.findByIdForUpdate(UUID.fromString(item.productId()));
            if (productOpt.isEmpty()) {
                publishFailed(event.orderId(), "Product not found: " + item.productId());
                return;
            }
            Product product = productOpt.get();
            if (product.getAvailableQuantity() < item.quantity()) {
                publishFailed(event.orderId(), "Insufficient stock for product: " + item.productId());
                return;
            }
            productItemPairs.add(Map.entry(product, item));
        }

        // All stock available: reserve
        String reservationId = UUID.randomUUID().toString();
        for (var pair : productItemPairs) {
            Product product = pair.getKey();
            int qty = pair.getValue().quantity();
            product.setReservedQuantity(product.getReservedQuantity() + qty);
            productRepo.save(product);
            reservationRepo.save(new Reservation(event.orderId(), product.getId(), qty));
        }

        kafkaTemplate.send(KafkaTopics.INVENTORY_RESERVED, event.orderId(),
                new InventoryReservedEvent(event.orderId(), reservationId, Instant.now()));
        log.info("Reserved inventory for order {}", event.orderId());
    }

    private void publishFailed(String orderId, String reason) {
        kafkaTemplate.send(KafkaTopics.INVENTORY_FAILED, orderId,
                new InventoryFailedEvent(orderId, reason, Instant.now()));
        log.warn("Inventory failed for order {}: {}", orderId, reason);
    }
}
