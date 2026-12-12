# orderService

Order service of jACApp. It owns orders and order items in PostgreSQL, enriches
order responses with user profiles from `userService`, and reacts to payment
events from `paymentService`.

```
client ──JWT──> apiGateway ──> orderService ──> PostgreSQL
                                   │  │
                        Redis cache│  │ internal API (X-Internal-Api-Key)
                                   │  └──> userService
                                   │
                          Kafka <──┘  CREATE_PAYMENT (consumed from paymentService)
```

## Endpoints

| Method | Path | Access | Description |
| --- | --- | --- | --- |
| `POST` | `/api/orders` | authenticated | Create an order for the current user. |
| `GET` | `/api/orders/{id}` | owner or `ADMIN` | Order with items and owner profile. |
| `GET` | `/api/orders` | `ADMIN` | Paged list with filters. |
| `GET` | `/api/orders/user/{userId}` | self or `ADMIN` | Orders of one user. |
| `PUT` | `/api/orders/{id}` | owner or `ADMIN` | Update an order. |
| `DELETE` | `/api/orders/{id}` | owner or `ADMIN` | Delete an order. |
| `GET` | `/api/items/...` | read: authenticated, write: `ADMIN` | Item catalogue. |
| `GET` | `/api/internal/orders/{id}` | `X-Internal-Api-Key` | Payment validation: id, user, status, total. |

Order creation and updates reject inactive users (`403`) and validate that every
referenced item exists, item ids are unique within an order, and quantities stay
within the allowed range. Only an `ADMIN` may change an order status; owners may
edit the items of a `NEW` order. Deleting an item is rejected (`409`) while any
order — including a soft-deleted one — still references it.

## Payment flow

1. `paymentService` asks `GET /api/internal/orders/{id}` before accepting a
   payment. The internal endpoint is not routed through the gateway and checks
   the owner profile: an inactive user gets `403`.
2. After a payment is stored, `paymentService` publishes `CREATE_PAYMENT` to
   Kafka (key = `orderId`, contract version `1.0`).
3. `PaymentEventConsumer` applies the event:
   - `SUCCESS` → order becomes `PAID`
   - `FAILED` → order becomes `CANCELLED`
   - any other current status → the event is ignored
4. Delivery is at-least-once. The consumer is idempotent (unknown event type or
   version, missing order, non-`NEW` order → log and skip), so duplicate events
   are safe.
5. `FAILED` → `CANCELLED` is an intentional product rule, not a transient
   error: the order cannot be paid again. Retrying would need a separate flow
   that reopens the order.

The topic is declared with `KafkaAdmin`, but Kafka does not update the
configuration of an existing topic: `partitions`, `replication factor` and
`retention.ms` apply only when the topic is created. Change an existing topic
explicitly before relying on a new value.

## Configuration

| Variable | Default | Purpose |
| --- | --- | --- |
| `POSTGRES_HOST` / `POSTGRES_DB` | `localhost` / `orderdb` | Database. |
| `POSTGRES_USER` / `POSTGRES_PASSWORD` | — | Database credentials. |
| `REDIS_HOST` / `REDIS_PORT` | `localhost` / `6379` | User profile cache (degrades to a miss if Redis is down). |
| `USER_SERVICE_URL` | `http://localhost:8081` | userService base URL. |
| `INTERNAL_API_KEY` | — (required) | Shared key for internal endpoints. |
| `KEYCLOAK_JWK_SET_URI` | local Keycloak | JWK set used to verify signatures. |
| `JWT_ISSUER_URI` | `http://localhost:8180/realms/jacapp` | Required `iss` claim. |
| `JWT_AUDIENCE` | `jacapp-api` | Required `aud` claim. |
| `KAFKA_BOOTSTRAP_SERVERS` | — (required) | Kafka brokers. |
| `KAFKA_CREATE_PAYMENT_REPLICAS` | `1` | Topic replication factor. |
| `KAFKA_CREATE_PAYMENT_RETENTION_MS` | `604800000` | 7-day retention. |

## Run and test

```bash
cd ../infra && docker compose up --build -d   # full stack via the gateway
./mvnw test     # unit tests
./mvnw verify   # unit + integration (Testcontainers PostgreSQL/Redis/Kafka, WireMock)
```

Schema is managed by Liquibase (`src/main/resources/db/changelog`) and applied
before the web server accepts requests. JaCoCo reports coverage under
`target/site/jacoco`.
