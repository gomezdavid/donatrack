# DonaTrack

A distributed donation management platform built with a microservices architecture. It connects donors, beneficiaries and administrators. It handles the donation lifecycle, matchmaking between needs and donations, pickup logistics with drivers, incentives (badges and rankings) and multichannel notifications.

Built as the year-long project for the **Systems Design** course (Diseño de Sistemas, UTN FRBA, 2026).

---

## Architecture

| Service | Responsibility | Port |
|---|---|---|
| `gateway-service` | Single entry point and rate limiting (Spring Cloud Gateway) | — |
| `discovery-service` | Service registry (Eureka) | 8761 |
| `auth-service` | Users, login (JWT and Google OAuth2), service-to-service tokens | 8085 |
| `donaciones-service` | Donations, needs, beneficiaries, matchmaking, CSV import | 8080 |
| `logistica-service` | Trucks, drivers, routes (external route generator via webhook), MongoDB | 8083 |
| `incentivos-service` | Missions, badges and monthly rankings | 8082 |
| `notificaciones-service` | Email (Gmail) and SMS/WhatsApp (Twilio) notifications | 8081 |
| `media-service` | Image storage on S3-compatible object storage (RustFS) | 8086 |
| `webClient-service` | Server-side rendered web client (Thymeleaf) | 8084 |
| `common-lib` | Shared code: JWT validation, security, DTOs | — |

**Infrastructure:** MySQL, MongoDB, RabbitMQ (async events using the outbox pattern), RustFS, n8n (badge publishing and ranking workflows).

**Observability:** Prometheus, Loki, Tempo and Grafana, with OpenTelemetry tracing and Alloy for log collection. A container autoheal handles self-recovery.

**Deployment:** Docker Compose on AWS EC2 with RDS, Caddy for automatic HTTPS, and a systemd timer that redeploys only the services that changed.

## Tech stack

- Java 21, Spring Boot 4, Spring Cloud (Gateway, Eureka)
- Maven multi-module reactor
- MySQL, MongoDB, RabbitMQ, S3-compatible storage
- Docker and Docker Compose
- JUnit, Mockito, Testcontainers
- Prometheus, Grafana, Loki, Tempo, OpenTelemetry
- AWS (EC2, RDS), Caddy, n8n

## Getting started

Requirements: Docker. For running services outside Docker you also need JDK 21 and Maven 3.9+.

```bash
cp .env.example .env      # optional: every variable has a local default
docker compose up --build -d
```

| Component | URL |
|---|---|
| Web client | http://localhost:8084 |
| Grafana | http://localhost:3000 |
| RabbitMQ console | http://localhost:15672 |
| RustFS console | http://localhost:9001 |
| n8n | http://localhost:5678 |

All secrets in this repository are **local development placeholders**. Real values (Gmail, Twilio, Google OAuth, route generator API key, JWT and service secrets) are supplied through environment variables. See `.env.example` and `infra/aws/env.example`.

### Build and test with Maven

```bash
mvn clean install                                   # builds common-lib first, then every service
mvn spring-boot:run -pl backend/donaciones-service  # run a single service
mvn test                                            # logistics tests need Docker (Testcontainers)
```

## Repository layout

```
├── backend/            # Spring Boot services + common-lib
├── frontend/           # Static UI prototypes
├── infra/aws/          # Production compose, Caddy, deploy and autodeploy scripts
├── observability/      # Prometheus, Loki, Tempo, Alloy and Grafana provisioning
├── n8n/                # Badge and ranking workflows
├── documentacion/      # Use cases, class diagrams, ERD, design notes (Spanish)
└── docker-compose.yml  # Full local environment
```

The detailed original documentation, in Spanish, is in [`documentacion/README-es.md`](documentacion/README-es.md).

## Authors

Group 01, Diseño de Sistemas, UTN FRBA (2026).
