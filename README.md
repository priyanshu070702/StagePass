# StagePass — Reactive Event Ticketing & Live Seat Availability

An intermediate microservices platform built with **Java 21**, **Spring Boot 3.4**, **Spring WebFlux**, **Reactive MongoDB**, **Apache Kafka**, and **Docker Compose**.

## Architecture

| Module | Port | Role |
| :--- | :--- | :--- |
| `api-gateway` | `8080` | Reactive Spring Cloud Gateway routing `/api/events/**`, `/api/bookings/**`, `/api/tickets/**` |
| `catalog-service` | `8081` | Event & tier catalog, atomic MongoDB seat holds, live SSE availability stream, Kafka release consumer |
| `booking-service` | `8082` | Non-blocking `WebClient` reservation, 10-minute hold expiration scheduler, Kafka Saga producer |
| `ticket-notification-service` | `8083` | Idempotent ticket issuance, Mailpit SMTP notifications, `@RetryableTopic` + Dead Letter Topic (`.DLT`) |
| `common-events` | — | Shared Java 21 `sealed interface` & `record` Kafka event contracts |

### Supporting Local Infrastructure (`docker-compose.yml`)
- **MongoDB 7** (`localhost:27017`) — separate databases per service (`stagepass_catalog`, `stagepass_booking`, `stagepass_tickets`)
- **Apache Kafka (KRaft)** (`localhost:9092`) — topic `stagepass.booking.events`
- **Kafka UI** (`http://localhost:8090`) — inspect topics, consumer groups, and DLT messages
- **Mailpit** (`http://localhost:8025` UI / `localhost:1025` SMTP) — inspect confirmation & void emails

## Prerequisites
- **Java 21+** (`JAVA_HOME` pointing to JDK 21 or 23)
- **Maven 3.9+**
- **Docker** (Docker Desktop or OrbStack)

## Quick Start

1. **Start infrastructure:**
   ```bash
   docker compose up -d
   ```

2. **Build & run unit tests:**
   ```bash
   mvn test
   ```

3. **Run the 4 services** (each in its own terminal):
   ```bash
   mvn -pl catalog-service spring-boot:run
   mvn -pl booking-service spring-boot:run
   mvn -pl ticket-notification-service spring-boot:run
   mvn -pl api-gateway spring-boot:run
   ```

## Try the End-to-End Flow (via `api-gateway` on `:8080`)

1. **Create an event:**
   ```bash
   curl -s -X POST http://localhost:8080/api/events \
     -H "Content-Type: application/json" \
     -d '{
       "title": "Midnight Synthwave Live",
       "venue": "Grand Hall",
       "eventDate": "2027-06-15T19:30:00Z",
       "tiers": [
         {"name": "VIP", "price": 150.00, "totalSeats": 20},
         {"name": "GA", "price": 60.00, "totalSeats": 200}
       ]
     }'
   ```

2. **Subscribe to live seat availability (SSE) in another terminal:**
   ```bash
   curl -N http://localhost:8080/api/events/<EVENT_ID>/availability/stream
   ```

3. **Reserve seats (creates a `PENDING_PAYMENT` hold):**
   ```bash
   curl -s -X POST http://localhost:8080/api/bookings \
     -H "Content-Type: application/json" \
     -d '{
       "eventId": "<EVENT_ID>",
       "customerEmail": "alex@example.com",
       "tierName": "VIP",
       "quantity": 2
     }'
   ```
   Watch the SSE stream drop `VIP` available seats from `20` to `18`.

4. **Confirm payment (triggers Kafka `BOOKING_CONFIRMED` -> ticket + email in Mailpit):**
   ```bash
   curl -s -X POST http://localhost:8080/api/bookings/<BOOKING_ID>/confirm
   ```
   Check the issued ticket:
   ```bash
   curl -s http://localhost:8080/api/tickets/booking/<BOOKING_ID>
   ```
   Open Mailpit at `http://localhost:8025` to view the confirmation email.

5. **Cancel a booking (triggers Kafka `BOOKING_CANCELLED` -> releases seats + voids ticket):**
   ```bash
   curl -s -X POST "http://localhost:8080/api/bookings/<BOOKING_ID>/cancel?reason=PLAN_CHANGED"
   ```
   Watch the SSE stream restore `VIP` available seats back to `20`.
# StagePass
