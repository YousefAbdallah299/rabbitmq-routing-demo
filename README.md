# RabbitMQ Messenger

RabbitMQ Messenger is a small multi-service demo that shows two common RabbitMQ routing patterns from a browser:

- Direct routing: one message goes to the primary consumer.
- Fanout routing: one message is broadcast to every queue bound to the fanout exchange.

The project contains three Spring Boot services, a static frontend served by Nginx, and a RabbitMQ broker with the management UI enabled. Docker Compose runs the full stack locally.

## What This App Demonstrates

The browser sends a message to the producer service. The producer publishes the message to RabbitMQ. One or both consumer services receive the message from their queues and stream the received events back to the browser with Server-Sent Events (SSE).

```text
Browser
  |
  | POST /api/producer/messages
  v
Producer service
  |
  | DIRECT route -> message.direct exchange -> primary queue
  | FANOUT route -> message.broadcast exchange -> primary queue + secondary queue
  v
RabbitMQ
  |
  | primary queue   -> Primary Consumer   -> SSE stream
  | secondary queue -> Broadcast Consumer -> SSE stream
  v
Browser dashboard
```

## Services

| Service | Port | Purpose |
| --- | --- | --- |
| `frontend` | `3000` | Static HTML/CSS/JS dashboard served by Nginx. Also proxies `/api/...` requests to the backend services. |
| `producer` | `9090` | Accepts messages from the frontend and publishes them to RabbitMQ. |
| `consumer` | `9091` | Primary consumer. Receives direct messages and fanout messages. Streams messages to the frontend over SSE. |
| `broadcast-consumer` | `9092` | Secondary consumer. Receives fanout messages only. Streams messages to the frontend over SSE. |
| `rabbitmq` | `5672`, `15672` | RabbitMQ broker and management UI. |

RabbitMQ management UI:

- URL: <http://localhost:15672>
- Username: `admin`
- Password: `admin`

## Routing Behavior

The producer supports two route values:

| Route | RabbitMQ path | Visible result |
| --- | --- | --- |
| `DIRECT` | `message.direct` exchange with routing key `message.consumer.primary` | Only the Primary Consumer panel receives the message. |
| `FANOUT` | `message.broadcast` fanout exchange | Both the Primary Consumer and Broadcast Consumer panels receive the message. |

If the request does not include a `route`, the producer defaults to `DIRECT`.

## RabbitMQ Topology

The services declare their own exchanges, queues, bindings, and dead-letter queues when they start.

Producer:

- Publishes direct messages to `message.direct`.
- Publishes broadcast messages to `message.broadcast`.
- Uses Spring Integration gateways and AMQP outbound adapters.

Primary consumer:

- Queue: `message.consumer.primary`
- Bound to direct exchange: `message.direct` using routing key `message.consumer.primary`
- Bound to fanout exchange: `message.broadcast`
- Dead-letter queue: `message.consumer.primary.dead`

Broadcast consumer:

- Queue: `message.consumer.secondary`
- Bound to fanout exchange: `message.broadcast`
- Dead-letter queue: `message.consumer.secondary.dead`

Both consumers disable requeue on rejected listener messages, so failed messages are rejected and routed to their dead-letter queues instead of being retried forever.

## API

### Publish a message

Through the frontend/Nginx proxy:

```http
POST http://localhost:3000/api/producer/messages
Content-Type: application/json
```

Request body:

```json
{
  "sender": "frontend",
  "content": "Hello from RabbitMQ",
  "route": "FANOUT"
}
```

`sender` and `content` are required. `route` can be `DIRECT` or `FANOUT`.

Response:

```json
{
  "id": "generated-message-id",
  "sender": "frontend",
  "content": "Hello from RabbitMQ",
  "route": "FANOUT",
  "status": "PUBLISHED",
  "publishedAt": "2026-06-08T12:00:00Z"
}
```

### Stream primary consumer messages

```http
GET http://localhost:3000/api/consumer/messages/stream
```

### Stream broadcast consumer messages

```http
GET http://localhost:3000/api/broadcast-consumer/messages/stream
```

The frontend opens both streams with `EventSource` and renders each received RabbitMQ message in the dashboard.

## Run Locally

Requirements:

- Docker and Docker Compose
- Java 17 and Maven only if you want to run the Spring services outside Docker

Start everything:

```bash
docker compose up --build
```

Then open:

- App dashboard: <http://localhost:3000>
- RabbitMQ management: <http://localhost:15672>

Stop the stack:

```bash
docker compose down
```

Remove the RabbitMQ volume as well:

```bash
docker compose down -v
```

## Project Structure

```text
.
├── docker-compose.yml
├── producer/
│   └── Spring Boot service that publishes messages to RabbitMQ
├── consumer/
│   └── Spring Boot service for the primary queue and SSE stream
├── broadcast-consumer/
│   └── Spring Boot service for the secondary fanout queue and SSE stream
└── frontend/
    └── Static dashboard served by Nginx
```

## Health Checks

Docker Compose uses a RabbitMQ container healthcheck:

```yaml
healthcheck:
  test: ["CMD", "rabbitmq-diagnostics", "-q", "ping"]
```

The Spring services depend on that RabbitMQ healthcheck so they start after the broker is ready. The app does not use separate HTTP health endpoints for the producer or consumer services.

## Useful Development Notes

- Nginx proxies frontend API calls so the browser can use same-origin URLs such as `/api/producer/messages`.
- SSE proxy buffering is disabled in `frontend/nginx.conf` for the consumer streams.
- CORS is configured in the consumer services for local frontend origins.
- RabbitMQ connection settings can be overridden with environment variables such as `SPRING_RABBITMQ_HOST`, `SPRING_RABBITMQ_USERNAME`, and `SPRING_RABBITMQ_PASSWORD`.
