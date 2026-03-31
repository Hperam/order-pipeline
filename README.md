# Event-Driven Order Pipeline

Kafka-based microservices system: order creation, inventory reservation, and notifications via domain events with the Outbox Pattern.

## Architecture

```
order-service (8081) ---- Kafka ---- inventory-service (8082)
                            |
                            +------- notification-service (8083)
```

Each service has its own PostgreSQL database. Communication is exclusively via Kafka events defined in `shared-events`.

## Key Patterns

- **Outbox Pattern**: Orders write to a local outbox table in the same transaction. A poller publishes events to Kafka. Guarantees at-least-once delivery without distributed transactions.
- **Idempotent consumer**: Inventory service checks for existing reservations before processing, handling Kafka redelivery safely.
- **Pessimistic locking**: Stock reservation uses `SELECT FOR UPDATE` to prevent overselling under concurrent load.
- **Saga (choreography)**: No central orchestrator. Each service reacts to events and publishes its own outcome events.

## Quick Start

```bash
docker-compose up
```

Services start on ports 8081 (order), 8082 (inventory), 8083 (notification).

## Event Flow

1. `POST /api/v1/orders` on order-service creates an order
2. OutboxPoller publishes `order.created` to Kafka
3. inventory-service reserves stock, publishes `inventory.reserved` (or `inventory.failed`)
4. notification-service sends notifications for all event types

## API Reference

### Order Service (port 8081)
- `POST /api/v1/orders` - create order
- `GET /api/v1/orders/{id}` - get order status
- `POST /api/v1/orders/{id}/cancel` - cancel order

### Inventory Service (port 8082)
- `GET /api/v1/products` - list products with stock
- `POST /api/v1/products` - add product
- `PUT /api/v1/products/{id}/stock` - update stock level

### Notification Service (port 8083)
- `GET /api/v1/notifications/{customerId}` - notification history

## Running Tests

```bash
mvn test
```
