package io.spotny.reactiveorders.runtime;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.spotny.reactiveorders.api.CustomerStatsResponse;
import io.spotny.reactiveorders.domain.Order;
import io.spotny.reactiveorders.domain.OrderEvent;
import io.spotny.reactiveorders.domain.OrderEventType;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public final class CustomerRegistry {

    private final int maxBacklogPerCustomer;
    private final long processingDelayMs;
    private final ConcurrentHashMap<String, Entry> entries = new ConcurrentHashMap<>();

    private final MeterRegistry meterRegistry;
    private final MetricsRecorder metrics;

    public CustomerRegistry(int maxBacklogPerCustomer, long processingDelayMs, MeterRegistry meterRegistry, MetricsRecorder metrics) {
        this.maxBacklogPerCustomer = maxBacklogPerCustomer;
        this.processingDelayMs = processingDelayMs;
        this.meterRegistry = meterRegistry;
        this.metrics = metrics;

        Gauge.builder("customers_active", entries, ConcurrentHashMap::size)
                .description("Number of active customer processors")
                .register(meterRegistry);
    }

    public Mono<OrderEvent> submit(Order order) {
        var entry = entries.computeIfAbsent(order.customerId(), this::createEntry);
        var current = entry.backlog.get();

        if (current >= maxBacklogPerCustomer) {
            metrics.incRejected();
            return Mono.just(new OrderEvent(
                    OrderEventType.REJECTED_BACKPRESSURE,
                    order.customerId(),
                    order.orderId(),
                    Instant.now(),
                    "Rejected: backlog " + current + " >= " + maxBacklogPerCustomer
            ));
        }

        entry.backlog.incrementAndGet();
        metrics.addToBacklogTotal(+1);
        metrics.incAccepted();

        return entry.processor.enqueue(order)
                .thenReturn(new OrderEvent(
                        OrderEventType.ACCEPTED,
                        order.customerId(),
                        order.orderId(),
                        Instant.now(),
                        "Order accepted into mailbox"
                ))
                .onErrorResume(ex -> {
                    // Se por algum motivo o enqueue falhar, reverte backlog e contabiliza como rejeição
                    entry.backlog.decrementAndGet();
                    metrics.addToBacklogTotal(-1);
                    metrics.incRejected();

                    return Mono.just(new OrderEvent(
                            OrderEventType.REJECTED_BACKPRESSURE,
                            order.customerId(),
                            order.orderId(),
                            Instant.now(),
                            "Rejected: enqueue failed: " + ex.getMessage()
                    ));
                });
    }

    public Flux<OrderEvent> events(String customerId) {
        Entry entry = entries.computeIfAbsent(customerId, this::createEntry);
        return entry.processor.eventStream();
    }

    private Entry createEntry(String customerId) {
        CustomerProcessor processor = new CustomerProcessor(customerId, processingDelayMs);
        Entry entry = new Entry(processor);

        metrics.registerCustomerBacklogGauge(meterRegistry, customerId, entry.backlog);

        // Quando termina (PROCESSED/FAILED), decrementa backlog e métricas
        processor.eventStream().subscribe(evt -> {
            if (evt.type() == OrderEventType.PROCESSED) {
                entry.backlog.decrementAndGet();
                metrics.addToBacklogTotal(-1);
                metrics.incProcessed();
            } else if (evt.type() == OrderEventType.FAILED) {
                entry.backlog.decrementAndGet();
                metrics.addToBacklogTotal(-1);
                metrics.incFailed();
            }
        });

        return entry;
    }

    private static final class Entry {
        final CustomerProcessor processor;
        final AtomicInteger backlog = new AtomicInteger(0);

        Entry(CustomerProcessor processor) {
            this.processor = processor;
        }
    }

    public Mono<CustomerStatsResponse> stats(String customerId) {
        Entry entry = entries.computeIfAbsent(customerId, this::createEntry);

        int backlog = entry.backlog.get();
        int processed = entry.processor.getProcessedCount();
        BigDecimal total = entry.processor.getTotalAmount();

        return Mono.just(new CustomerStatsResponse(customerId, backlog, processed, total));
    }
}
