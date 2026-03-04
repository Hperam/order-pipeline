package com.harshith.events;

import java.time.Instant;

public record InventoryFailedEvent(String orderId, String reason, Instant failedAt) {}
