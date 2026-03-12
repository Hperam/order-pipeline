package com.harshith.order.api;

import java.math.BigDecimal;
import java.util.List;

public record CreateOrderRequest(String customerId, List<OrderItemRequest> items) {
    public record OrderItemRequest(String productId, int quantity, BigDecimal price) {}
}
