#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
CUSTOMER_ID="${1:-c-1}"
AMOUNT="${2:-10.00}"
ORDER_ID="${3:-o-$(date +%s%N)}"

curl -s -i -X POST "${BASE_URL}/orders" \
  -H "Content-Type: application/json" \
  -d "{\"orderId\":\"${ORDER_ID}\",\"customerId\":\"${CUSTOMER_ID}\",\"amount\":${AMOUNT}}"
