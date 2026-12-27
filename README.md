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

```text
paypilot/
├── backend/      # Java / Spring Boot REST API, domain layer, JWT security & Razorpay sync
├── frontend/     # React web dashboard (Overview, Payments, Integrations, Sync History, Settings)
├── database/     # Docker Compose & PostgreSQL schema
└── ai-service/   # Python AI service integration
