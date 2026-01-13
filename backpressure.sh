for i in {1..200}; do
  curl -s -o /dev/null -w "%{http_code}\n" -X POST http://localhost:8080/orders \
    -H "Content-Type: application/json" \
    -d "{\"orderId\":\"bp-$i\",\"customerId\":\"c-1\",\"amount\":1.00}" &
done
wait
