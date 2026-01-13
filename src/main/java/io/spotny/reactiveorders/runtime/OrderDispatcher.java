package io.spotny.reactiveorders.runtime;

import io.spotny.reactiveorders.api.CustomerStatsResponse;
import io.spotny.reactiveorders.domain.Order;
import io.spotny.reactiveorders.domain.OrderEvent;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public final class OrderDispatcher {
    private final CustomerRegistry registry;

    public OrderDispatcher(CustomerRegistry registry) {
        this.registry = registry;
    }

    public Mono<OrderEvent> submit(Order order) {
        return registry.submit(order);
    }

    public Flux<OrderEvent> events(String customerId) {
        return registry.events(customerId);
    }

    public Mono<CustomerStatsResponse> stats(String customerId) {
        return registry.stats(customerId);
    }
}
