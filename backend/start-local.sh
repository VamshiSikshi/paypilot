#!/usr/bin/env bash

set -eo pipefail

if [ ! -f .env ]; then
  echo "ERROR: backend/.env file not found."
  exit 1
fi

set -a
source .env
set +a

export PAYPILOT_RAZORPAY_TOKEN_ENCRYPTION_KEY_BASE64="$RAZORPAY_TOKEN_ENCRYPTION_KEY_BASE64"
export PAYPILOT_RAZORPAY_TOKEN_ENCRYPTION_KEY_VERSION="$RAZORPAY_TOKEN_ENCRYPTION_KEY_VERSION"

if [ -z "${PAYPILOT_JWT_SECRET:-}" ]; then
  echo "ERROR: PAYPILOT_JWT_SECRET is missing."
  exit 1
fi

if [ -z "$PAYPILOT_RAZORPAY_TOKEN_ENCRYPTION_KEY_BASE64" ]; then
  echo "ERROR: Razorpay encryption key is missing."
  exit 1
fi

echo "Starting PayPilot backend..."
mvn spring-boot:run -Dspring-boot.run.profiles=local
