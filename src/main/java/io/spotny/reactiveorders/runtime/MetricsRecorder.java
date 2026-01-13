package io.spotny.reactiveorders.runtime;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public final class MetricsRecorder {
    private final Counter accepted;
    private final Counter rejected;

    private final Counter processed;
    private final Counter failed;

    private final AtomicInteger backlogTotal = new AtomicInteger(0);

    // guardamos refs para gauges por customer (útil para debug/demo)
    private final Map<String, AtomicInteger> backlogByCustomer = new ConcurrentHashMap<>();

    public MetricsRecorder(MeterRegistry registry) {
        this.accepted = Counter.builder("orders_submitted_total")
                .tag("result", "accepted")
                .register(registry);

        this.rejected = Counter.builder("orders_submitted_total")
                .tag("result", "rejected_backpressure")
                .register(registry);

        this.processed = Counter.builder("orders_processed_total")
                .tag("result", "processed")
                .register(registry);

        this.failed = Counter.builder("orders_processed_total")
                .tag("result", "failed")
                .register(registry);

        Gauge.builder("backlog_total", backlogTotal, AtomicInteger::get)
                .description("Total backlog across all customers")
                .register(registry);
    }

    public void registerCustomerBacklogGauge(MeterRegistry registry, String customerId, AtomicInteger backlogRef) {
        backlogByCustomer.put(customerId, backlogRef);

        Gauge.builder("backlog_by_customer", backlogRef, AtomicInteger::get)
                .tag("customerId", customerId)
                .description("Backlog per customer")
                .register(registry);
    }

    public void incAccepted() { accepted.increment(); }
    public void incRejected() { rejected.increment(); }

    public void incProcessed() { processed.increment(); }
    public void incFailed() { failed.increment(); }

    public void addToBacklogTotal(int delta) {
        backlogTotal.addAndGet(delta);
    }
}
