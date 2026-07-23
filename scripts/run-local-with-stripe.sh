#!/usr/bin/env bash

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_FILE="${ENV_FILE:-$ROOT_DIR/.env}"
APP_PORT="${APP_PORT:-9090}"
WEBHOOK_PATH="${WEBHOOK_PATH:-/api/stripe/webhook}"
FORWARD_URL="${FORWARD_URL:-http://localhost:${APP_PORT}${WEBHOOK_PATH}}"
SPRING_RUN_CMD="${SPRING_RUN_CMD:-bash ./mvnw spring-boot:run}"

if ! command -v stripe >/dev/null 2>&1; then
  echo "Stripe CLI is not installed or not in PATH." >&2
  exit 1
fi

if [[ ! -f "$ENV_FILE" ]]; then
  echo "Missing env file: $ENV_FILE" >&2
  exit 1
fi

stripe_log="$(mktemp)"
stripe_pid=""

cleanup() {
  if [[ -n "$stripe_pid" ]] && kill -0 "$stripe_pid" >/dev/null 2>&1; then
    kill "$stripe_pid" >/dev/null 2>&1 || true
    wait "$stripe_pid" 2>/dev/null || true
  fi
  rm -f "$stripe_log"
}

trap cleanup EXIT INT TERM

echo "Starting Stripe CLI and forwarding webhooks to $FORWARD_URL"
(
  cd "$ROOT_DIR"
  stripe listen --forward-to "$FORWARD_URL"
) >"$stripe_log" 2>&1 &
stripe_pid=$!

secret=""
for _ in {1..120}; do
  if ! kill -0 "$stripe_pid" >/dev/null 2>&1; then
    echo "Stripe CLI exited before exposing a webhook secret." >&2
    cat "$stripe_log" >&2
    exit 1
  fi

  if grep -Eo 'whsec_[A-Za-z0-9_]+' "$stripe_log" >/dev/null 2>&1; then
    secret="$(grep -Eo 'whsec_[A-Za-z0-9_]+' "$stripe_log" | head -n1)"
    break
  fi

  sleep 1
done

if [[ -z "$secret" ]]; then
  echo "Timed out waiting for Stripe CLI webhook secret." >&2
  cat "$stripe_log" >&2
  exit 1
fi

export STRIPE_WEBHOOK_SECRET="$secret"

echo "Using Stripe webhook secret: $STRIPE_WEBHOOK_SECRET"
echo "Starting Spring Boot on port $APP_PORT"

cd "$ROOT_DIR"
exec bash -lc "$SPRING_RUN_CMD"
