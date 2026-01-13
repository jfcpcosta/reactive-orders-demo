package io.spotny.reactiveorders.runtime;

import io.spotny.reactiveorders.domain.Order;
import io.spotny.reactiveorders.domain.OrderEvent;
import io.spotny.reactiveorders.domain.OrderEventType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public final class CustomerProcessor {

    private static final Logger log = LoggerFactory.getLogger(CustomerProcessor.class);

    private final String customerId;
    private final long processingDelayMs;

    // mailbox (unicast: um consumidor)
    private final Sinks.Many<Order> mailbox;

    // events (multicast: vários listeners, SSE etc.)
    private final Sinks.Many<OrderEvent> events;

    // estado privado
    private final AtomicInteger processedCount = new AtomicInteger(0);
    private final AtomicReference<BigDecimal> totalAmount = new AtomicReference<>(BigDecimal.ZERO);

    public CustomerProcessor(String customerId, long processingDelayMs) {
        this.customerId = customerId;
        this.processingDelayMs = processingDelayMs;

        this.events = Sinks.many().multicast().onBackpressureBuffer();
        this.mailbox = Sinks.many().unicast().onBackpressureBuffer();

        // consumo sequencial (concatMap) para simular mailbox real
        this.mailbox.asFlux()
                .concatMap(this::processSafely)
                .subscribe(
                        evt -> events.tryEmitNext(evt),
                        err -> events.tryEmitNext(new OrderEvent(
                                OrderEventType.FAILED, customerId, "N/A", Instant.now(),
                                "Processor crashed unexpectedly: " + err.getMessage()
                        ))
                );
    }

    public Mono<Void> enqueue(Order order) {
        Sinks.EmitResult res = mailbox.tryEmitNext(order);
        if (res.isSuccess()) {
            return Mono.empty();
        }
        return Mono.error(new RuntimeException("Mailbox emit failed: " + res));
    }

    public Flux<OrderEvent> eventStream() {
        return events.asFlux();
    }

    private Mono<OrderEvent> processSafely(Order order) {
        return process(order)
                .onErrorResume(ex -> {
                    log.warn("order_failed customerId={} orderId={} error={}",
                            customerId, order.orderId(), ex.toString()
                    );

                    return Mono.just(new OrderEvent(
                                    OrderEventType.FAILED, customerId, order.orderId(), Instant.now(),
                                    "Processing failed: " + ex.getMessage()
                            ));
                });
    }

    private Mono<OrderEvent> process(Order order) {
        // Simular latência I/O
        boolean shouldFail = Math.abs(order.orderId().hashCode()) % 20 == 0;

        return Mono.delay(Duration.ofMillis(processingDelayMs))
                .flatMap(tick -> {
                    if (shouldFail) {
                        return Mono.error(new RuntimeException("Simulated failure for demo"));
                    }

                    int count = processedCount.incrementAndGet();
                    totalAmount.updateAndGet(curr -> curr.add(order.amount()));

                    log.info("order_processed customerId={} orderId={} count={} total={}",
                            customerId, order.orderId(), count, totalAmount.get()
                    );

                    return Mono.just(new OrderEvent(
                            OrderEventType.PROCESSED, customerId, order.orderId(), Instant.now(),
                            "Processed #" + count + " | total=" + totalAmount.get()
                    ));
                });
    }

    public int getProcessedCount() {
        return processedCount.get();
    }

    public BigDecimal getTotalAmount() {
        return totalAmount.get();
    }
}
