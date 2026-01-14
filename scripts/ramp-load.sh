#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
CUSTOMER_ID="${1:-c-1}"

STAGES=(20 50 100 150)     # nº de pedidos por fase
CONCURRENCY=(5 10 25 50)   # concorrência por fase
SLEEP_BETWEEN=2            # segundos entre fases

echo "== Ramp load for customer=${CUSTOMER_ID} at ${BASE_URL} =="

for idx in "${!STAGES[@]}"; do
  N="${STAGES[$idx]}"
  C="${CONCURRENCY[$idx]}"

  echo ""
  echo "-- Stage $((idx+1)) : n=${N} concurrency=${C} --"

  # estatística simples: conta 202 vs 429
  tmpfile="$(mktemp)"
  trap 'rm -f "$tmpfile"' EXIT

  # dispara N pedidos, com no máximo C em paralelo
  for i in $(seq 1 "$N"); do
    (
      oid="r-$(date +%s%N)-${i}"
      code=$(curl -s -o /dev/null -w "%{http_code}" -X POST "${BASE_URL}/orders" \
        -H "Content-Type: application/json" \
        -d "{\"orderId\":\"${oid}\",\"customerId\":\"${CUSTOMER_ID}\",\"amount\":1.00}")
      echo "$code" >> "$tmpfile"
    ) &

    # limita concorrência
    if (( i % C == 0 )); then
      wait
    fi
  done

  wait

  ok=$(grep -c "^202$" "$tmpfile" || true)
  rej=$(grep -c "^429$" "$tmpfile" || true)
  other=$(( N - ok - rej ))

  echo "Results: 202=${ok} 429=${rej} other=${other}"
  echo "Stats: $(curl -s "${BASE_URL}/customers/${CUSTOMER_ID}/stats")"

  sleep "$SLEEP_BETWEEN"
done

echo ""
echo "Done."
