package com.harshith.events;

import java.time.Instant;

public record OrderConfirmedEvent(String orderId, Instant confirmedAt) {}
