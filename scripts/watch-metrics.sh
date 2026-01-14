#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"

curl -s "${BASE_URL}/actuator/prometheus" | grep -E \
"orders_submitted_total|orders_processed_total|backlog_total|customers_active|backlog_by_customer"
