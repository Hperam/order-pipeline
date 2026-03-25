package com.harshith.inventory;

import com.harshith.events.*;
import com.harshith.inventory.model.Product;
import com.harshith.inventory.model.Reservation;
import com.harshith.inventory.repository.ProductRepository;
import com.harshith.inventory.repository.ReservationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderEventConsumerTest {

    @Mock ProductRepository productRepo;
    @Mock ReservationRepository reservationRepo;
    @Mock KafkaTemplate<String, Object> kafkaTemplate;

    @Test
    void reservesStockAndPublishesReservedEvent() {
        UUID productId = UUID.randomUUID();
        Product product = new Product();
        product.setName("Widget");
        product.setSku("W-001");
        product.setStockQuantity(10);
        product.setReservedQuantity(0);
        product.setPrice(new BigDecimal("5.00"));

        when(reservationRepo.existsByOrderId("order-1")).thenReturn(false);
        when(productRepo.findByIdForUpdate(productId)).thenReturn(Optional.of(product));
        when(productRepo.save(any())).thenReturn(product);
        when(reservationRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var consumer = new com.harshith.inventory.kafka.OrderEventConsumer(productRepo, reservationRepo, kafkaTemplate);
        var event = new OrderCreatedEvent(
                "order-1", "cust-1",
                List.of(new OrderItem(productId.toString(), 2, new BigDecimal("5.00"))),
                new BigDecimal("10.00"), Instant.now()
        );

        consumer.onOrderCreated(event);

        verify(kafkaTemplate).send(eq(KafkaTopics.INVENTORY_RESERVED), eq("order-1"), any(InventoryReservedEvent.class));
    }

    @Test
    void idempotency_skipsAlreadyProcessedOrder() {
        when(reservationRepo.existsByOrderId("order-2")).thenReturn(true);

        var consumer = new com.harshith.inventory.kafka.OrderEventConsumer(productRepo, reservationRepo, kafkaTemplate);
        var event = new OrderCreatedEvent("order-2", "cust-1", List.of(), BigDecimal.ZERO, Instant.now());
        consumer.onOrderCreated(event);

        verify(productRepo, never()).findByIdForUpdate(any());
        verify(kafkaTemplate, never()).send(anyString(), anyString(), any());
    }

    @Test
    void publishesFailedEventWhenInsufficientStock() {
        UUID productId = UUID.randomUUID();
        Product product = new Product();
        product.setName("Widget");
        product.setSku("W-002");
        product.setStockQuantity(1);
        product.setReservedQuantity(0);
        product.setPrice(new BigDecimal("5.00"));

        when(reservationRepo.existsByOrderId("order-3")).thenReturn(false);
        when(productRepo.findByIdForUpdate(productId)).thenReturn(Optional.of(product));

        var consumer = new com.harshith.inventory.kafka.OrderEventConsumer(productRepo, reservationRepo, kafkaTemplate);
        var event = new OrderCreatedEvent(
                "order-3", "cust-1",
                List.of(new OrderItem(productId.toString(), 5, new BigDecimal("5.00"))),
                new BigDecimal("25.00"), Instant.now()
        );

        consumer.onOrderCreated(event);

        verify(kafkaTemplate).send(eq(KafkaTopics.INVENTORY_FAILED), eq("order-3"), any(InventoryFailedEvent.class));
    }
}
