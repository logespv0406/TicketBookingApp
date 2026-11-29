# TicketBook

A production-style movie and event ticket booking platform (BookMyShow-style) built with **Java 21, Spring Boot 3 and React**. The core focus is solving the hardest problem in ticketing: **making sure two people can never book the same seat, even under heavy concurrent load.**

---

## Table of Contents

1. [Overview](#overview)
2. [Features](#features)
3. [Architecture](#architecture)
4. [Tech Stack](#tech-stack)
5. [Database Design](#database-design)
6. [Seat Locking: How Double Booking Is Prevented](#seat-locking-how-double-booking-is-prevented)
7. [Booking and Payment Flow](#booking-and-payment-flow)
8. [API Overview](#api-overview)
9. [Getting Started](#getting-started)
10. [Project Structure](#project-structure)
11. [Testing](#testing)
12. [Performance and Load Testing](#performance-and-load-testing)
13. [CI/CD and Deployment](#cicd-and-deployment)
14. [Observability](#observability)
15. [Roadmap](#roadmap)
16. [Future Improvements](#future-improvements)
17. [Author](#author)

---

## Overview

TicketBook lets customers browse movies and shows by city, pick seats on a live seat map, pay online and receive an e-ticket by email. Theatre admins manage theatres, screens, movies, shows and pricing.

The project is designed to demonstrate production-level backend engineering:

- Concurrency-safe seat reservation (Redis locks + database constraints)
- Secure authentication with rotating refresh tokens and role-based access
- Idempotent payment handling with webhook support
- Asynchronous processing for notifications and ticket generation
- Versioned database migrations, automated tests, CI/CD, containerization and monitoring

## Features

### Customer
- Register, log in, refresh and log out (JWT access tokens + rotating refresh tokens)
- Browse cities, movies, theatres and showtimes with filters and pagination
- Live seat map with real-time availability updates
- Select seats, which are temporarily locked (about 5 minutes) while paying
- Online payment (Razorpay, test mode)
- E-ticket as PDF with QR code, delivered by email
- Booking history, cancellation and refunds

### Admin
- Manage theatres, screens (with automatic seat-grid generation), movies and shows
- Set pricing per seat type
- Prevent overlapping shows on the same screen
- View bookings and basic analytics

### Platform
- Role-based access control: `CUSTOMER`, `ADMIN`, `SUPER_ADMIN`
- Global exception handling with consistent error responses
- OpenAPI / Swagger documentation
- Scheduled cleanup of expired bookings and locks

## Architecture

A **modular monolith**, structured so that modules can later be split into services.

```
React (TypeScript)
        │
 Nginx / Reverse proxy
        │
Spring Boot application
 ├── auth          users, JWT, refresh tokens, roles
 ├── catalog       cities, theatres, screens, movies, shows
 ├── inventory     show seats, seat locking (the hard part)
 ├── booking       booking lifecycle, expiry, cancellation
 ├── payment       Razorpay integration, webhooks, refunds
 └── notification  email, PDF ticket and QR generation
        │
 PostgreSQL     Redis     Message broker (Kafka / RabbitMQ)
```

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Backend | Spring Boot 3.3, Spring Data JPA, Spring Security |
| Auth | JWT (jjwt), BCrypt, rotating refresh tokens |
| Database | PostgreSQL 16, Flyway migrations |
| Cache / Locks | Redis 7 |
| Messaging | Kafka or RabbitMQ |
| Frontend | React, TypeScript, Tailwind CSS, React Query |
| Payments | Razorpay (test mode) |
| API Docs | springdoc OpenAPI / Swagger UI |
| Testing | JUnit 5, Mockito, Testcontainers, k6 |
| DevOps | Docker, Docker Compose, GitHub Actions |
| Monitoring | Spring Actuator, Prometheus, Grafana |

## Database Design

Main tables:

| Table | Purpose |
|---|---|
| `users`, `refresh_tokens` | Accounts, roles, hashed refresh tokens |
| `cities`, `theatres`, `screens`, `seats` | Physical venue structure |
| `movies`, `shows` | What plays, where and when |
| `show_seats` | Per-show seat inventory: `AVAILABLE`, `LOCKED`, `BOOKED`, with a version column |
| `bookings`, `booking_seats` | Reservation lifecycle and the seats in each booking |
| `payments` | Gateway references, status and amounts |

Key rules:
- A **unique constraint** on `(show_id, seat_id)` in `show_seats` is the last line of defence against double booking.
- All schema changes go through **Flyway** (`V1`, `V2`, ...). Applied migrations are never edited.
- Hibernate only validates the schema (`ddl-auto: validate`).

## Seat Locking: How Double Booking Is Prevented

Seat reservation uses layered protection:

1. **Redis lock (fast path):** selecting seats runs `SET seat:{showId}:{seatId} {userId} NX EX 300`. A Lua script locks all selected seats atomically (all or nothing).
2. **Optimistic locking in PostgreSQL:** a `@Version` column on `show_seats` makes concurrent updates fail instead of silently overwriting each other.
3. **Transactional confirmation:** after successful payment, a single transaction verifies the lock still belongs to the user, marks seats `BOOKED` and confirms the booking.
4. **Automatic expiry:** if payment is not completed, the Redis TTL releases the lock and a scheduled job marks the pending booking `EXPIRED`.
5. **Idempotency:** payment webhooks use idempotency keys so duplicate callbacks never confirm a booking twice.
6. **Fallback:** if Redis is unavailable, the system falls back to database pessimistic locking (`SELECT ... FOR UPDATE SKIP LOCKED`).

Edge cases handled:
- Payment succeeds after the lock expired (automatic refund flow)
- The same user opens multiple tabs
- Webhook arrives before the browser redirect
- Duplicate webhook delivery

## Booking and Payment Flow

```
Select seats ─► Lock seats (Redis + DB) ─► Create pending booking (expires in 5 min)
      │
      ▼
Create payment order ─► User pays ─► Gateway webhook (idempotent)
      │
      ▼
Verify lock + mark seats BOOKED ─► Confirm booking
      │
      ▼
Event published ─► Generate PDF + QR ─► Email e-ticket
```

## API Overview

Full interactive documentation is available at `http://localhost:8080/swagger-ui.html`.

| Area | Endpoints |
|---|---|
| Auth | `POST /api/auth/register`, `/login`, `/refresh`, `/logout` |
| Users | `GET /api/users/me` |
| Catalog (public) | `GET /api/cities`, `/api/movies`, `/api/shows?movieId=&city=&date=` |
| Seats | `GET /api/shows/{id}/seats` |
| Booking | `POST /api/bookings/lock`, `POST /api/bookings/{id}/pay`, `POST /api/bookings/{id}/cancel`, `GET /api/bookings/me` |
| Payment | `POST /api/payments/webhook` |
| Admin | `/api/admin/theatres`, `/screens`, `/movies`, `/shows` (CRUD) |

Errors follow the RFC 7807 `ProblemDetail` format.

## Getting Started

### Prerequisites
- Java 21
- Docker Desktop
- Maven (or use the included `mvnw`)
- Node.js 20+ (for the frontend)

### Run the backend

```bash
# 1. Start PostgreSQL and Redis
docker compose up -d

# 2. Start the application
./mvnw spring-boot:run
```

The app starts on `http://localhost:8080`. Flyway applies all migrations automatically on startup.

> **Note:** if ports 5432 or 6379 are already in use on your machine, change the host ports in `docker-compose.yml` and update `DB_URL` accordingly.

### Environment variables

| Variable | Description | Default (dev only) |
|---|---|---|
| `DB_URL` | JDBC URL | `jdbc:postgresql://localhost:5432/ticketbook` |
| `DB_USER` / `DB_PASSWORD` | Database credentials | `ticketbook` |
| `JWT_SECRET` | Base64 secret, 256 bits or more | dev placeholder |

Never use the default secrets in production. Generate one with `openssl rand -base64 32`.

### Run the frontend

```bash
cd frontend
npm install
npm run dev
```

## Project Structure

```
ticketbook/
├── docker-compose.yml
├── pom.xml
├── frontend/                      React + TypeScript app
└── src
    ├── main/java/com/ticketbook
    │   ├── common/                security, config, exception handling
    │   ├── auth/
    │   ├── catalog/
    │   ├── inventory/
    │   ├── booking/
    │   ├── payment/
    │   └── notification/
    │       (each module: controller / service / repository / entity / dto)
    └── main/resources/db/migration   Flyway migrations
```

## Testing

```bash
./mvnw test
```

Docker must be running, because integration tests use **Testcontainers** to start real PostgreSQL and Redis instances.

Test coverage includes:
- Authentication flow (register, login, refresh rotation, role protection)
- Show-overlap validation
- Seat locking and booking flow
- **Concurrency test:** 500 threads attempt to book the same seat, and exactly one succeeds

## Performance and Load Testing

Load tests are written with **k6**.

| Scenario | Result |
|---|---|
| Browse shows (read-heavy) | _to be added_ |
| Seat lock under contention | _to be added_ |
| Full booking flow | _to be added_ |

_Results and graphs will be added after Week 8._

## CI/CD and Deployment

- **GitHub Actions** runs build and tests on every push and pull request
- **Docker** images for the backend and frontend
- Deployment target: AWS or Render (configuration and live URL to be added)

## Observability

- Spring Actuator health and metrics endpoints
- Prometheus metrics scraping
- Grafana dashboards for request rate, latency, error rate and active seat locks
- Structured application logging

## Roadmap

- [x] Week 1: Project setup, Flyway, JWT auth with refresh tokens and roles
- [ ] Week 2: Catalog (theatres, screens, movies, shows, admin CRUD)
- [ ] Week 3: Seat inventory and seat map API
- [ ] Week 4: Seat locking (Redis + optimistic locking), expiry job
- [ ] Week 5: Booking flow, Razorpay integration, webhooks, idempotency
- [ ] Week 6: Notifications (email, PDF ticket with QR), cancellation and refunds
- [ ] Week 7: React frontend (seat picker, live updates, booking history)
- [ ] Week 8: Load testing, CI/CD, Docker, monitoring, documentation

## Future Improvements

- Coupons and offers
- Waitlist for sold-out shows
- Dynamic pricing
- Recommendations
- Analytics dashboard for admins
- Split into microservices (inventory and payment first)
- Multi-city and multi-language support

## Author

**Loges**
GitHub: [logespv0406](https://github.com/logespv0406)
