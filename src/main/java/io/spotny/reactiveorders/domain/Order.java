package io.spotny.reactiveorders.domain;

import java.math.BigDecimal;

public record Order(
        String orderId,
        String customerId,
        BigDecimal amount
) {
}
