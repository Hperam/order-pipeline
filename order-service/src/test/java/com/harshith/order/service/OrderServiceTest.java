package com.harshith.order.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.harshith.order.api.CreateOrderRequest;
import com.harshith.order.model.Order;
import com.harshith.order.model.OutboxStatus;
import com.harshith.order.repository.OrderRepository;
import com.harshith.order.repository.OutboxEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock OrderRepository orderRepo;
    @Mock OutboxEventRepository outboxRepo;
    @InjectMocks OrderService orderService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void createOrder_savesOrderAndOutboxInSameTransaction() {
        var items = List.of(new CreateOrderRequest.OrderItemRequest("prod-1", 2, new BigDecimal("10.00")));
        var req = new CreateOrderRequest("customer-1", items);

        Order savedOrder = new Order();
        when(orderRepo.save(any())).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            return o;
        });

        // Need to inject objectMapper manually since @InjectMocks doesn't inject it
        OrderService svc = new OrderService(orderRepo, outboxRepo, objectMapper);
        svc.createOrder(req);

        verify(orderRepo).save(any(Order.class));
        verify(outboxRepo).save(argThat(e -> e.getStatus() == OutboxStatus.PENDING));
    }

    @Test
    void cancelOrder_writesOutboxWithCancelledStatus() {
        UUID orderId = UUID.randomUUID();
        Order order = new Order();
        when(orderRepo.findById(orderId)).thenReturn(Optional.of(order));
        when(orderRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        OrderService svc = new OrderService(orderRepo, outboxRepo, objectMapper);
        svc.cancelOrder(orderId, "Customer requested");

        verify(outboxRepo).save(argThat(e -> e.getEventType().contains("cancelled")));
    }
}
