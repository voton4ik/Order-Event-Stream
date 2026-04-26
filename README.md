# Order Event Stream

Spring Boot application for order processing via Apache Kafka event streaming.

## Architecture

```
┌─────────────────────────────────────────────────────────────────────┐
│                          Docker Compose                             │
│   ┌──────────────────────┐        ┌──────────────────────────────┐  │
│   │  Kafka (KRaft)       │        │  PostgreSQL                  │  │
│   │  port: 9092          │        │  port: 5432 / db: orderdb    │  │
│   └──────────┬───────────┘        └──────────────┬───────────────┘  │
└──────────────┼──────────────────────────────────┼───────────────────┘
               │                                  │
    ┌──────────▼──────────┐           ┌───────────▼───────────────────┐
    │   order-service     │           │     processing-service        │
    │   port: 8080        │           │     port: 8081                │
    │                     │           │                               │
    │  POST /orders       │─publish──▶│  orders.created topic         │
    │  GET  /orders       │           │                               │
    │  GET  /orders/{id}  │           │  ┌─ StatusConsumer ──────┐    │
    │  PATCH/orders/{id}  │◀─PATCH────│  │  → PATCH /orders/id   │    │
    │        /status      │           │  └───────────────────────┘    │
    │                     │           │  ┌─ NotificationConsumer ─┐   │
    │  Table: orders      │           │  │  → log + notifications │   │
    └─────────────────────┘           │  └────────────────────────┘   │
                                      │  ┌─ AnalyticsConsumer ───┐    │
                                      │  │  → order_analytics    │    │
                                      │  └───────────────────────┘    │
                                      │                               │
                                      │  Tables: notifications,       │
                                      │          order_analytics      │
                                      └───────────────────────────────┘
```

### Kafka Topic

| Topic            | Partitions | Replication | Message key    |
|------------------|------------|-------------|----------------|
| `orders.created` | 3          | 1           | orderId (UUID) |

### Consumer Groups

Each consumer runs in its **own group** so all three independently receive and process every event in parallel:

| Consumer             | Group ID                        |
|----------------------|---------------------------------|
| StatusConsumer       | `order-processors-status`       |
| NotificationConsumer | `order-processors-notification` |
| AnalyticsConsumer    | `order-processors-analytics`   |

> **Note:** A single shared group `order-processors` would cause Kafka to deliver each message to only one of the three consumers (load balancing). Separate groups with the common prefix `order-processors-*` are used so all three consumers process every order.

---

## Requirements

- Java 21
- Maven 3.9+
- Docker & Docker Compose

---

## Running the project

### 1. Start infrastructure

```bash
docker-compose up -d
```

Wait ~15 seconds for Kafka and PostgreSQL to become ready.

### 2. Start order-service

```bash
cd order-service
mvn spring-boot:run
```

### 3. Start processing-service (new terminal)

```bash
cd processing-service
mvn spring-boot:run
```

---

## REST API

### Create an order

```bash
curl -X POST http://localhost:8080/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerName": "Ivan Petrov",
    "product": "Laptop",
    "quantity": 2,
    "price": 75000.00
  }'
```

**Response 201:**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "customerName": "Ivan Petrov",
  "product": "Laptop",
  "quantity": 2,
  "price": 75000.00,
  "status": "CREATED",
  "createdAt": "2026-04-26T12:00:00"
}
```

---

### Get order by ID

```bash
curl http://localhost:8080/orders/550e8400-e29b-41d4-a716-446655440000
```

**Response 200** — order object. **Response 404** if not found:
```json
{
  "message": "Order not found: 550e8400-e29b-41d4-a716-446655440000",
  "timestamp": "2026-04-26T12:00:01"
}
```

---

### Get all orders

```bash
curl http://localhost:8080/orders
```

---

### Update order status

```bash
curl -X PATCH http://localhost:8080/orders/550e8400-e29b-41d4-a716-446655440000/status \
  -H "Content-Type: text/plain" \
  -d "COMPLETED"
```

Accepted values: `CREATED`, `PROCESSING`, `COMPLETED`, `FAILED`.

**Response 200** — updated order object.

---

## Error responses

**400 — validation error:**
```json
{
  "errors": [
    { "field": "customerName", "message": "must not be blank" },
    { "field": "quantity",     "message": "must be greater than or equal to 1" }
  ],
  "timestamp": "2026-04-26T12:00:00"
}
```

**404 — order not found:**
```json
{
  "message": "Order not found: <uuid>",
  "timestamp": "2026-04-26T12:00:00"
}
```

---

## Event flow

When an order is created:

1. `order-service` validates the request, saves the order with status `CREATED`, and publishes an event to the `orders.created` topic.
2. **StatusConsumer** — sends `PATCH /orders/{id}/status` with body `PROCESSING` back to `order-service`.
3. **NotificationConsumer** — logs `[NOTIFICATION] Order {id} for {name}: {product} x{qty}` and saves a record to the `notifications` table.
4. **AnalyticsConsumer** — saves a record to the `order_analytics` table.

Steps 2–4 execute in parallel.
