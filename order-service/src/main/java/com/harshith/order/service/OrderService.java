package com.harshith.order.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.harshith.events.*;
import com.harshith.order.api.CreateOrderRequest;
import com.harshith.order.model.*;
import com.harshith.order.repository.OrderRepository;
import com.harshith.order.repository.OutboxEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private final OrderRepository orderRepo;
    private final OutboxEventRepository outboxRepo;
    private final ObjectMapper objectMapper;

    public OrderService(OrderRepository orderRepo, OutboxEventRepository outboxRepo, ObjectMapper objectMapper) {
        this.orderRepo = orderRepo;
        this.outboxRepo = outboxRepo;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        Order order = new Order();
        order.setCustomerId(request.customerId());
        order.setTotalAmount(BigDecimal.ZERO);

        BigDecimal total = BigDecimal.ZERO;
        for (var item : request.items()) {
            OrderItem orderItem = new OrderItem(order, item.productId(), item.quantity(), item.price());
            order.getItems().add(orderItem);
            total = total.add(item.price().multiply(BigDecimal.valueOf(item.quantity())));
        }
        order.setTotalAmount(total);
        orderRepo.save(order);

        List<com.harshith.events.OrderItem> eventItems = request.items().stream()
                .map(i -> new com.harshith.events.OrderItem(i.productId(), i.quantity(), i.price()))
                .collect(Collectors.toList());

        OrderCreatedEvent event = new OrderCreatedEvent(
                order.getId().toString(), request.customerId(), eventItems, total, Instant.now());
        writeOutbox(order.getId().toString(), KafkaTopics.ORDER_CREATED, event);
        return order;
    }

    @Transactional
    public Order confirmOrder(UUID orderId) {
        Order order = orderRepo.findById(orderId).orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        order.setStatus(OrderStatus.CONFIRMED);
        orderRepo.save(order);
        writeOutbox(orderId.toString(), KafkaTopics.ORDER_CONFIRMED, new OrderConfirmedEvent(orderId.toString(), Instant.now()));
        return order;
    }

    @Transactional
    public Order cancelOrder(UUID orderId, String reason) {
        Order order = orderRepo.findById(orderId).orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        order.setStatus(OrderStatus.CANCELLED);
        orderRepo.save(order);
        writeOutbox(orderId.toString(), KafkaTopics.ORDER_CANCELLED, new OrderCancelledEvent(orderId.toString(), reason, Instant.now()));
        return order;
    }

    private void writeOutbox(String aggregateId, String topic, Object event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            outboxRepo.save(new OutboxEvent(aggregateId, topic, payload));
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize event", e);
        }
    }
}
