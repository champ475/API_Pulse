# API Pulse

A lightweight API monitoring and analytics platform, built with Spring Boot. Every request to the bundled sample e-commerce API (Users, Products, Orders) is automatically captured — in the background, without slowing down responses — and surfaced through an admin analytics dashboard: most-used endpoints, slowest endpoints, error rates, traffic timelines, and more.

Built as a production-inspired, interview-realistic backend project — clean layered architecture, JWT auth, DTOs, global exception handling, pagination/sorting/filtering, and Swagger docs.

## Contents

- [Features](#features)
- [Stack](#stack)
- [Architecture](#architecture)
- [Quick start (Docker)](#quick-start-docker)
- [Running locally without Docker](#running-locally-without-docker)
- [Using the app](#using-the-app)
- [API reference](#api-reference)
- [Project structure](#project-structure)
- [Configuration](#configuration)
- [Design notes / known v1 tradeoffs](#design-notes--known-v1-tradeoffs)

## Features

- JWT authentication (register/login), role-based access (`USER` / `ADMIN`)
- Sample app: Users, Products, Orders (full CRUD, owned by JWT-authenticated users)
- Automatic, non-blocking request logging (async filter, no external queue needed)
- Admin analytics dashboard: total requests, avg response time, status code distribution, error rate, most-used endpoints, slowest endpoints, most active users, traffic timeline
- Pagination, sorting, and filtering on every list endpoint
- Raw request-log search (admin)
- Global exception handling with consistent JSON error shape
- Bean Validation on all inputs
- Swagger / OpenAPI docs
- Docker + Docker Compose

## Stack

Java 21 · Spring Boot 3.3 · Spring Data JPA / Hibernate · Spring Security + JWT (jjwt) · PostgreSQL · Bean Validation · springdoc-openapi (Swagger UI) · Docker.

No Redis/Kafka/RabbitMQ/Elasticsearch/Kubernetes/microservices — deliberately kept to a single deployable Spring Boot app (see [Design notes](#design-notes--known-v1-tradeoffs)).

## Architecture

```
Client
  │
  ▼
REST APIs  ──▶  JWT filter  ──▶  RequestLoggingFilter (times request, hands off async)
                                          │                        │
                                          ▼                        ▼ (non-blocking)
                                  Controller → Service       @Async executor
                                          │                        │
                                          ▼                        ▼
                                     Repository ───────────▶ PostgreSQL
                                                                    │
                                                                    ▼
                                                    Analytics APIs (aggregate SQL)
                                                                    │
                                                                    ▼
                                                    Static admin dashboard (charts)
```

Every `/api/**` request passes through `RequestLoggingFilter`, which times the request and hands the result off to an `@Async` thread pool (`RequestLogService`) — so writing the log entry never blocks the actual response. Analytics endpoints run aggregate SQL over the resulting `request_logs` table. Analytics group by Spring's *matched route pattern* (e.g. `/api/products/{id}`), not the raw path, so `/api/products/5` and `/api/products/6` count as the same endpoint.

## Quick start (Docker)

Prerequisite: Docker + Docker Compose installed.

```bash
git clone https://github.com/champ475/API_Pulse.git
cd API_Pulse
docker compose up --build
```

This starts PostgreSQL and the app together. On first boot, the app auto-creates its schema (`hibernate.ddl-auto=update`) and seeds a default admin account:

| | |
|---|---|
| **Email** | `admin@apipulse.local` |
| **Password** | `Admin@12345` |

Once it's up:

- **Dashboard:** http://localhost:8080/dashboard/index.html
- **Swagger UI:** http://localhost:8080/swagger-ui.html

To stop: `Ctrl+C`, then `docker compose down` (add `-v` to also wipe the database volume).

> Override the seeded admin credentials via `ADMIN_EMAIL` / `ADMIN_PASSWORD` in `docker-compose.yml` before first boot.

## Running locally without Docker

Prerequisites: JDK 21, Maven, a running PostgreSQL instance.

```bash
# 1. Create the database
createdb api_pulse   # or: psql -U postgres -c "CREATE DATABASE api_pulse;"

# 2. Configure connection (defaults shown — override as needed)
export DB_URL=jdbc:postgresql://localhost:5432/api_pulse
export DB_USERNAME=postgres
export DB_PASSWORD=postgres
export JWT_SECRET=change-this-to-a-long-random-string-at-least-32-chars

# 3. Run
mvn spring-boot:run
```

All config is environment-driven — see `src/main/resources/application.yml` for the full list of overridable properties (`SERVER_PORT`, `CORS_ALLOWED_ORIGINS`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`, etc).

## Using the app

### Option A — the dashboard

Open `http://localhost:8080/dashboard/index.html`, sign in with the admin credentials above. It'll be empty until some traffic has been generated (see below), then charts populate.

### Option B — curl walkthrough

```bash
# Register a normal user
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Jane Doe","email":"jane@example.com","password":"password123"}'

# Log in as admin, grab the token
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@apipulse.local","password":"Admin@12345"}'
# -> copy "accessToken" from the response into ADMIN_TOKEN below

# Create a product (admin only)
curl -X POST http://localhost:8080/api/products \
  -H "Authorization: Bearer <ADMIN_TOKEN>" -H "Content-Type: application/json" \
  -d '{"name":"Keyboard","description":"Mechanical","price":49.99,"stock":100}'

# Generate some traffic
curl http://localhost:8080/api/products -H "Authorization: Bearer <ADMIN_TOKEN>"

# Check the dashboard data via API
curl -H "Authorization: Bearer <ADMIN_TOKEN>" http://localhost:8080/api/analytics/summary
```

Then refresh `http://localhost:8080/dashboard/index.html` to see it reflected visually.

## API reference

Full interactive docs (with a "try it out" console) are in Swagger UI: **http://localhost:8080/swagger-ui.html**. Summary:

| Area | Endpoints |
|---|---|
| Auth | `POST /api/auth/register`, `POST /api/auth/login` |
| Users | `GET/PUT /api/users/me` · `GET /api/users` · `GET/PUT/DELETE /api/users/{id}` *(admin)* |
| Products | `GET/POST /api/products` · `GET/PUT/DELETE /api/products/{id}` *(write ops admin-only)* |
| Orders | `POST /api/orders` · `GET /api/orders/me` · `GET /api/orders/{id}` · `GET /api/orders` *(admin)* · `PUT /api/orders/{id}/status` *(admin)* · `POST /api/orders/{id}/cancel` |
| Logs | `GET /api/logs` — search raw request logs, paginated/filterable/sortable *(admin)* |
| Analytics | `GET /api/analytics/summary` · `.../status-distribution` · `.../top-endpoints` · `.../slowest-endpoints` · `.../top-users` · `.../traffic-timeline` *(admin)* |

All list endpoints support:
- **Pagination:** `?page=0&size=20`
- **Sorting:** `?sort=field,asc` (or `desc`)
- **Filtering:** endpoint-specific query params (e.g. `/api/products?name=keyboard&minPrice=10&inStock=true`)

Auth: send `Authorization: Bearer <token>` on every request except `/api/auth/**`.

## Project structure

```
com.apipulse
├── config       security chain, CORS, OpenAPI/Swagger setup, async executor, default admin seeding
├── security     JWT issuing/validation, JWT auth filter, UserDetailsService
├── auth         register / login
├── user         user entity (doubles as the Spring Security principal), admin user management
├── product      product catalog CRUD (filter/sort/paginate)
├── order        order + order item CRUD, stock adjustment on create/cancel
├── logging      RequestLog entity, async logging filter, log search
├── analytics    dashboard aggregation queries
└── common       global exception handling, shared DTOs (ApiError, PageResponse)

src/main/resources/
├── application.yml         environment-driven config
└── static/dashboard/       admin dashboard (plain HTML/CSS/JS, no build step, no external deps)
```

Each domain package follows the same layering: `Controller → Service → Repository`, with DTOs for all request/response shapes and constructor injection throughout.

## Configuration

All configuration is environment-variable driven (see `src/main/resources/application.yml` for defaults):

| Variable | Purpose | Default |
|---|---|---|
| `SERVER_PORT` | HTTP port | `8080` |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | PostgreSQL connection | `jdbc:postgresql://localhost:5432/api_pulse` / `postgres` / `postgres` |
| `JWT_SECRET` | HMAC signing key (min 256 bits) | dev placeholder — **override in any real deployment** |
| `JWT_EXPIRATION_MS` | Token lifetime | `86400000` (24h) |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | Seeded default admin account | `admin@apipulse.local` / `Admin@12345` |
| `CORS_ALLOWED_ORIGINS` | Allowed origins | `http://localhost:8080` |
| `LOG_EXECUTOR_CORE_POOL_SIZE` / `_MAX_POOL_SIZE` / `_QUEUE_CAPACITY` | Async request-logging thread pool | `2` / `8` / `500` |

## Design notes / known v1 tradeoffs

Deliberate scope decisions for this version — not oversights:

- **Schema management:** `hibernate.ddl-auto=update`, no Flyway migrations. Fine for a demo/portfolio project; revisit before this ever holds real data.
- **No automated test suite** in this pass — everything below was instead verified with a full manual end-to-end pass (JDK/Maven/Postgres spun up locally, every endpoint exercised against a real database, request logs and analytics checked against real persisted rows).
- **Request logging is metadata-only** (method, matched route pattern, status, duration, username, IP) — no request/response body capture, to avoid PII/size concerns.
- **Single deployable app** — dashboard is static assets served by the same Spring Boot app as the API, no separate frontend build/deploy.
