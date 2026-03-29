# Architecture: Event-Driven Order Pipeline

## Overview

Three microservices communicate exclusively via Kafka events. The order-service uses the Outbox Pattern to guarantee at-least-once delivery without distributed transactions.

```
Client
  |
  v
POST /api/v1/orders (order-service:8081)
  |
  v
OrderService.createOrder()
  |-- Save Order + OrderItems   ]
  |-- Save OutboxEvent(PENDING) ] single @Transactional
  |
  v
OutboxPoller (every 1s)
  |-- Query PENDING OutboxEvents
  |-- Publish to Kafka
  |-- Mark PUBLISHED (or FAILED after 3 retries)

Kafka: order.created
  |
  +-- inventory-service (OrderEventConsumer)
  |     |-- Check idempotency (reservation exists?)
  |     |-- Acquire pessimistic lock on products
  |     |-- Reserve stock
  |     |-- Publish inventory.reserved or inventory.failed
  |
  +-- notification-service (NotificationConsumer)
        |-- Persist notification record
        |-- Log simulated send
```

## Outbox Pattern

The outbox table lives in the same database as the orders table. Writing both in one transaction guarantees they are consistent: either both are written or neither is.

The OutboxPoller runs every 1 second, reads PENDING events, and publishes them to Kafka. This decouples Kafka availability from the HTTP request path. If Kafka is down, orders still succeed and events will be published when Kafka recovers.

## Idempotency in Inventory Service

Before processing an `OrderCreatedEvent`, the consumer checks:
```sql
SELECT count(*) FROM reservations WHERE order_id = ?
```
If a reservation already exists, the event is skipped. This handles Kafka redelivery (at-least-once) without double-reserving stock.

## Kafka Topics

| Topic | Producer | Consumer | Payload |
|-------|----------|----------|---------|
| order.created | order-service | inventory-service, notification-service | OrderCreatedEvent |
| inventory.reserved | inventory-service | notification-service | InventoryReservedEvent |
| inventory.failed | inventory-service | notification-service | InventoryFailedEvent |
| order.confirmed | order-service | notification-service | OrderConfirmedEvent |
| order.cancelled | order-service | notification-service | OrderCancelledEvent |

## Data Isolation

Each service owns its own PostgreSQL database. Services never share a database or query each other's tables directly.
