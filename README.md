# DistributedTaskQueue

A distributed task queue built with **Spring Boot**, **RabbitMQ**, and **PostgreSQL**.

## Architecture

```
                   POST /api/jobs
                       │
                       ▼
┌──────────────────────────────────────────────┐
│                  JobController               │
│            (REST API with X-API-Key)         │
└──────────────────────┬───────────────────────┘
                       │
                       ▼
┌──────────────────────────────────────────────┐
│                TaskProducer                  │
│    Persist Job (PENDING) → Publish to MQ     │
└──────────────────────┬───────────────────────┘
                       │
                       ▼
              ┌────────────────┐
              │  task.exchange  │
              │    (topic)      │
              └───┬──┬──┬──┬───┘
          ┌───────┘  │  │  └───────┐
          ▼          ▼  ▼          ▼
   task.queue.0  task.queue.1  task.queue.2  task.queue.3
          │          │  │          │
          └──────────┴──┴──────────┘
                       │
                       ▼
┌──────────────────────────────────────────────┐
│               TaskConsumer                   │
│   Load Job → IN_PROGRESS → COMPLETED/FAILED  │
│   retryCount >= maxRetries → task.dlq        │
└──────────────────────┬───────────────────────┘
                       │ (nack without requeue)
                       ▼
              ┌────────────────┐
              │    task.dlx     │
              │    (topic)      │
              └───────┬────────┘
                      │
                      ▼
              ┌────────────────┐
              │   task.dlq      │
              │  (TTL: 60s)     │
              │  → task.exchange │
              └────────────────┘
```

## Queue Routing Table

| Queue | Routing Key | DL Exchange | DL Routing Key |
|---|---|---|---|
| `task.queue.0` | `task.group.0` | `task.dlx` | `task.queue.0.dlq` |
| `task.queue.1` | `task.group.1` | `task.dlx` | `task.queue.1.dlq` |
| `task.queue.2` | `task.group.2` | `task.dlx` | `task.queue.2.dlq` |
| `task.queue.3` | `task.group.3` | `task.dlx` | `task.queue.3.dlq` |
| `task.dlq` | `#` (from `task.dlx`) | `task.exchange` | TTL 60s → retry |

## API Endpoints

All endpoints require header `X-API-Key: <api.key>`.

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/jobs` | Submit a job. Body: `{"jobType":"...", "payload":"...", "priority":1, "userId":"..."}` |
| `GET` | `/api/jobs/{id}` | Get job by UUID |
| `GET` | `/api/jobs?status=PENDING` | List jobs filtered by status |
| `GET` | `/api/jobs/stats` | Counts per status and per consumer group |

### Status Codes
- `202` — Job submitted
- `200` — Success
- `400` — Validation error
- `401` — Missing/invalid API key
- `404` — Job not found

## Quick Start

### Docker Compose

```bash
docker compose up -d
```

The app starts at `http://localhost:8080`. RabbitMQ management UI at `http://localhost:15672`.

### Local Development

1. Start infrastructure:
   ```bash
   docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management
   docker run -d --name pg -p 5432:5432 -e POSTGRES_DB=taskqueue_db -e POSTGRES_PASSWORD=postgres postgres:15-alpine
   ```

2. Run the app:
   ```bash
   ./mvnw spring-boot:run
   ```

3. Submit a job:
   ```bash
   curl -X POST http://localhost:8080/api/jobs \
     -H "Content-Type: application/json" \
     -H "X-API-Key: taskqueue-secret-key" \
     -d '{"jobType":"EMAIL","payload":"{\"to\":\"a@b.com\"}","priority":1}'
   ```

### Configuration

Copy `.env.example` to `.env` and adjust values. Key properties:

| Property | Default |
|---|---|
| `api.key` | `taskqueue-secret-key` |
| `DB_USERNAME` | `postgres` |
| `DB_PASSWORD` | `postgres` |

## Testing

```bash
# Unit tests
mvn test

# Unit tests only (skip integration)
mvn test -Dtest="*Test" -DfailIfNoTests=false
```

Requires Docker for integration tests (TestContainers).
