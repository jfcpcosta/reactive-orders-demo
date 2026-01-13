package io.spotny.reactiveorders.api;

import java.math.BigDecimal;

public record CustomerStatsResponse(
        String customerId,
        int backlog,
        int processedCount,
        BigDecimal totalAmount
) {
}
