# DistributedTaskQueue

A distributed task queue built with **Spring Boot** and **RabbitMQ**.

## Stack

- Java 21, Spring Boot 3.4, Maven
- **RabbitMQ** — message broker (topic exchange with 4 queues)
- **PostgreSQL** — task persistence
- **Lombok**, **Actuator** for monitoring

## Quick Start

1. Start RabbitMQ and PostgreSQL:
   ```
   docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management
   docker run -d --name pg -p 5432:5432 -e POSTGRES_DB=taskqueue_db -e POSTGRES_PASSWORD=postgres postgres:16
   ```

2. Build and run:
   ```bash
   ./mvnw spring-boot:run
   ```

3. The app starts on `http://localhost:8080`.

## Architecture

- **Exchange**: `task.exchange` (topic)
- **Queues**: `task.queue.0` – `task.queue.3`, bound with routing keys `task.group.0` – `task.group.3`
- **Dead Letter Queue**: `task.dlq` — holds failed messages, retries after 60s

## Configuration

Copy `.env.example` to `.env` and adjust values. See `src/main/resources/application.yml` for defaults.
