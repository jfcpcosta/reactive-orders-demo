package io.spotny.reactiveorders.api;

import java.math.BigDecimal;

public record OrderRequest(
        String orderId,
        String customerId,
        BigDecimal amount
) {
}
