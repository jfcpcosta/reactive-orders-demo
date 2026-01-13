package io.spotny.reactiveorders.domain;

import java.time.Instant;

public record OrderEvent(
        OrderEventType type,
        String customerId,
        String orderId,
        Instant timestamp,
        String details
) {
}
