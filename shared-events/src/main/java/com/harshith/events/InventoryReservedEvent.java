package com.harshith.events;

import java.time.Instant;

public record InventoryReservedEvent(String orderId, String reservationId, Instant reservedAt) {}
