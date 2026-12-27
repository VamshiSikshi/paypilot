# PayPilot

AI-powered financial operations and payment intelligence platform for Razorpay merchant businesses.

## Overview

PayPilot helps merchants connect their Razorpay accounts, synchronize payment data reliably, monitor sync history, and surface financial insights through a unified dashboard.

### Key Capabilities
- **Merchant Authentication & Security:** Stateless JWT authentication (`JwtAuthenticationFilter`), merchant-scoped access, and Google OAuth support.
- **Razorpay Integration & Payment Sync:** Pluggable `RazorpayPaymentFetcher` architecture supporting both:
  - **Fixture mode** (`FixtureRazorpayPaymentFetcher`) using local baseline data (`payments-baseline.json`) for deterministic development and testing.
  - **Live mode** (`LiveRazorpayPaymentFetcher`) for real Razorpay merchant synchronization.
- **Idempotent Persistence:** Repeated payment sync runs update existing records in place without creating duplicate rows.
- **Sync Job Tracking:** Full audit trail of `PENDING`, `RUNNING`, `COMPLETED`, and `FAILED` synchronization jobs (`MANUAL` / triggered) exposed in the **Sync History** dashboard.
- **AI & Financial Operations Domain:** Modular backend domain layer covering orders, payments, refunds, settlements, reconciliation, webhooks, audit logs, AI conversations, AI insights, and action executions.

## Repository Structure

paypilot/
├── backend/      # Java / Spring Boot REST API, domain layer, JWT security & Razorpay sync
├── frontend/     # React web dashboard (Overview, Payments, Integrations, Sync History, Settings)
├── database/     # Docker Compose & PostgreSQL schema
└── ai-service/   # Python AI service integration

## Tech Stack

- **Backend:** Java, Spring Boot, Spring Security (JWT), Spring Data JPA / Hibernate
- **Database:** PostgreSQL (`localhost:5433/paypilot` via Docker Compose)
- **Frontend:** React, Vite (`localhost:5173`)
- **AI Service:** Python
- **Testing:** JUnit / Spring Boot Test (386 automated tests)

## Prerequisites

- **Java** (JDK 21+ / project toolchain) & **Maven**
- **Docker** & **Docker Compose** (for PostgreSQL)
- **Node.js** & **npm** (for the frontend)

## Environment Variables

Configure these before starting the backend (see `.env.example` for defaults):

| Variable | Description |
| :--- | :--- |
| `RAZORPAY_TOKEN_ENCRYPTION_KEY_BASE64` | **Required.** Base64-encoded encryption key used for Razorpay token storage. |
| `POSTGRES_USER` | PostgreSQL username (default: `paypilot`). |
| `POSTGRES_DB` | PostgreSQL database name (default: `paypilot`). |

## Getting Started

### 1. Start PostgreSQL

docker compose -f database/docker-compose.yml up -d

### 2. Run the Backend

cd backend
export RAZORPAY_TOKEN_ENCRYPTION_KEY_BASE64="<your-base64-key>"
mvn spring-boot:run

The API starts on `http://localhost:8080`.

### 3. Run the Frontend

cd frontend
npm install
npm run dev

The dashboard runs on `http://localhost:5173`.

## API Quick Reference

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/v1/auth/login` | Authenticate merchant user and receive a JWT access token. |
| `GET` | `/api/v1/auth/me` | Fetch the currently authenticated merchant user profile. |
| `GET` | `/api/v1/dashboard/overview` | Retrieve dashboard overview metrics. |
| `GET` | `/api/v1/payments?page=0&size=10` | List paginated payments for the authenticated merchant. |
| `POST` | `/api/v1/payments/sync` | Trigger a payment synchronization job (idempotent). |

### Triggering a Payment Sync (cURL)

LOGIN_JSON=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"merchantAccountId":"<merchant-account-id>","email":"<email>","password":"<password>"}')

TOKEN=$(printf '%s' "$LOGIN_JSON" | node -e "const d = JSON.parse(require('fs').readFileSync(0,'utf8')); console.log(d.accessToken ?? d.token ?? '');")

curl -i -s -X POST http://localhost:8080/api/v1/payments/sync \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json"

*Note: In local fixture mode, ensure a `CONNECTED` row exists in `razorpay_connections` for your test merchant.*

## Running Tests

cd backend
mvn test

Latest verified test run: **386 tests run, 0 failures, 0 errors, 0 skipped**.
