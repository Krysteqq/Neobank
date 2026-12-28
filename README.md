<div align="center">

# 🏦 Neobank

**A mini neobank built end to end: double-entry ledger, idempotent transfers, fraud rules and live notifications.**

[![CI](https://github.com/krystianaugustyn/Neobank/actions/workflows/ci.yml/badge.svg)](https://github.com/krystianaugustyn/Neobank/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F?logo=springboot&logoColor=white)
![React](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=black)
![TypeScript](https://img.shields.io/badge/TypeScript-3178C6?logo=typescript&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white)
![Kafka](https://img.shields.io/badge/Kafka-231F20?logo=apachekafka&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-7-DC382D?logo=redis&logoColor=white)

</div>

---

A **Spring Boot modular monolith** with a **React + TypeScript** frontend. The project focuses on the parts of a banking backend where correctness matters: moving money safely, surviving retries and duplicate requests, keeping an audit trail and reacting to events in real time.

## 📸 Screenshots

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/accounts.png" alt="Accounts page with balances in PLN, EUR and USD" />
      <br /><sub><b>Accounts</b>: one account per currency, create new accounts in PLN, EUR or USD</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/history.png" alt="Transfer history table with incoming and outgoing transfers" />
      <br /><sub><b>Transfer history</b>: paginated, incoming and outgoing amounts highlighted</sub>
    </td>
  </tr>
</table>

## ✨ Highlights

| | |
|---|---|
| 📒 **Double-entry ledger** | Every money movement is a transaction of balanced entries. Balances are never edited directly. |
| 🔁 **Idempotent transfers** | The `Idempotency-Key` header makes retries safe: the same request returns the original result, a reused key with a different payload gets `409 Conflict`. |
| 🛡️ **Fraud rules** | Maximum single amount, maximum transfers per minute, rolling 24 h limit per currency (`422`). |
| 🚦 **Rate limiting** | Redis-backed: 5 requests/min per IP on login and register, 60 requests/min per user elsewhere (`429` + `Retry-After`). |
| 📤 **Transactional outbox** | Events are saved in the same transaction as the transfer and relayed to Kafka, so none is lost and none is sent for a rolled-back transfer. |
| 🔔 **Live notifications** | Kafka consumer → deduplicated notification → pushed to the browser over WebSocket right after commit. |
| 💱 **Currency exchange** | Between a user's own accounts, using stored rates, posted to the ledger as a balanced transaction. |
| 🧪 **Real integration tests** | Testcontainers start PostgreSQL, Redis and Kafka, nothing is mocked. |

## 🧱 Architecture

The backend is a modular monolith. Each module owns its tables and exposes a small public surface (service, DTOs, exceptions); controllers live in `web`, entities and repositories in `domain`.

```mermaid
flowchart LR
    UI[React frontend] -->|REST + JWT| API[Spring Boot API]
    UI <-->|WebSocket| API
    API --> PG[(PostgreSQL)]
    API --> RD[(Redis<br/>rate limiting)]
    API --> KF[[Kafka]]
```

| Module | Responsibility |
|---|---|
| `auth` | Registration, login, JWT and refresh tokens, security configuration |
| `accounts` | User accounts and system accounts |
| `ledger` | Double-entry transactions and entries, deposits, account statement |
| `transfers` | Idempotent transfers and paginated history |
| `fx` | Exchange rates and currency exchange |
| `fraud` | Transfer limits and the transfer log they are based on |
| `notification` | Kafka consumer, notification storage, WebSocket push |
| `common` | Rate limiting, transactional outbox, shared events and error handling |

### How a transfer becomes a notification

```mermaid
sequenceDiagram
    participant C as Client
    participant T as TransferService
    participant DB as PostgreSQL
    participant R as OutboxRelay
    participant K as Kafka
    participant N as NotificationConsumer
    participant W as WebSocket

    C->>T: POST /api/transfers (Idempotency-Key)
    T->>DB: fraud check, ledger entries, transfer, outbox event (one transaction)
    T-->>C: 201 Created
    R->>DB: poll unsent outbox events (every second)
    R->>K: publish to transfer-events
    K->>N: consume event
    N->>DB: save notification (unique per event and user)
    N->>W: push after commit
    W-->>C: notification arrives live
```

## 🛠️ Tech stack

| Layer | Technologies |
|---|---|
| **Backend** | Java 21, Spring Boot 4.2 (Web MVC, Security, Data JPA, Validation, WebSocket, Actuator), JJWT, springdoc-openapi, Gradle |
| **Data & messaging** | PostgreSQL 16 with Flyway migrations, Redis 7, Apache Kafka |
| **Frontend** | React 19, TypeScript, Vite, React Router, IBM Plex Sans. Auth via React Context and a small custom `useFetch` hook, no UI library |
| **Testing** | JUnit 5, Testcontainers (PostgreSQL, Redis, Kafka), Spring Security Test, AssertJ, Awaitility |
| **CI** | GitHub Actions runs the backend tests on every push to `main` and on pull requests |

## 🚀 Getting started

**Prerequisites:** JDK 21, Docker, Node.js 20+

**1. Start the infrastructure** (PostgreSQL on `5433`, Redis on `6379`, Kafka on `9092`):

```bash
cd neobank
docker compose up -d
```

**2. Run the backend** on `http://localhost:8080`:

```bash
./gradlew bootRun
```

Flyway creates the schema and seeds the system accounts and exchange rates on first start. Swagger UI is at `http://localhost:8080/swagger-ui.html`. Configuration lives in `src/main/resources/application.yml`; the JWT secret can be overridden with the `JWT_SECRET` environment variable (the default is for local development only).

**3. Run the frontend** on `http://localhost:5173`:

```bash
cd frontend
npm install
npm run dev
```

The Vite dev server proxies `/api` and `/ws` to the backend, so no CORS setup is needed.

### 🎮 Try it out

1. Register two users in the UI and log in as the first one.
2. Create an account (for example PLN).
3. Money enters the system only through the admin-only `POST /api/deposits` endpoint. Promote your user and log in again to get a fresh token:
   ```sql
   UPDATE users SET role = 'ADMIN' WHERE email = 'you@example.com';
   ```
   Then call `POST /api/deposits` with `{ "accountId": "<your account id>", "amount": 1000 }` from Swagger UI (authorize with your token).
4. Create an account for the second user, copy its id and send a transfer from the first user. The second user sees the notification appear **live** on the Notifications page.

## 📡 API overview

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/auth/register` | Create a user |
| `POST` | `/api/auth/login` | Log in, returns tokens |
| `POST` | `/api/auth/refresh` | Exchange a refresh token for a new access token |
| `POST` | `/api/auth/logout` | Revoke a refresh token |
| `GET` | `/api/me` | Current user |
| `GET` `POST` | `/api/accounts` | List accounts / create an account |
| `GET` | `/api/accounts/{id}/entries` | Paginated ledger entries of an account |
| `POST` | `/api/deposits` | Deposit money (admin only) |
| `POST` | `/api/transfers` | Transfer between accounts (requires `Idempotency-Key`) |
| `GET` | `/api/transfers` | Paginated transfer history |
| `POST` | `/api/exchanges` | Exchange currency between own accounts |
| `GET` | `/api/notifications` | Notifications of the current user |
| `POST` | `/api/notifications/{id}/read` | Mark a notification as read |
| `WS` | `/ws/notifications?token=<JWT>` | Live notifications |

Full request and response schemas are in Swagger UI.

## 🧪 Tests

```bash
cd neobank
./gradlew test
```

Docker must be running: the integration tests start real PostgreSQL, Redis and Kafka containers instead of mocking them. The suite covers transfers (including idempotency), fraud rules, rate limiting, currency exchange, the Kafka-backed notification pipeline (including event deduplication) and WebSocket delivery.

## 📁 Project structure

```
neobank/
├── src/main/java/io/github/krysteq/neobank/
│   ├── auth/  accounts/  ledger/  transfers/  fx/  fraud/  notification/
│   └── common/            # rate limiting, outbox, shared events and errors
├── src/main/resources/db/migration/   # Flyway migrations
├── src/test/java/                     # integration tests (Testcontainers)
├── docker-compose.yml                 # PostgreSQL, Redis, Kafka
└── frontend/                          # React + TypeScript + Vite
    └── src/ api/  auth/  components/  hook/  pages/  styles/  utils/
```

## 🔭 Known limitations and ideas

- The frontend does not use refresh tokens yet: when the 15-minute access token expires, the user is logged out.
- The unread notifications and the notification list cover the first page of results only.
- The transfer form takes the recipient's account id; looking up a recipient by e-mail would be a natural next step.
- Exchange rates are static (seeded by a migration, PLN↔EUR and PLN↔USD only) rather than fetched from a provider.
- Containerizing the application itself (a Dockerfile and a full `docker-compose` setup) and running the frontend build in CI.