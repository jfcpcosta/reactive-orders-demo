package io.spotny.reactiveorders.api;

import io.spotny.reactiveorders.domain.Order;
import io.spotny.reactiveorders.domain.OrderEventType;
import io.spotny.reactiveorders.runtime.OrderDispatcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    private final OrderDispatcher dispatcher;

    public OrderController(OrderDispatcher dispatcher) {
        this.dispatcher = dispatcher;
    }

    @PostMapping("/orders")
    public Mono<ResponseEntity<OrderAccepted>> create(@RequestBody OrderRequest req) {
        var order = new Order(req.orderId(), req.customerId(), req.amount());

        log.info("order_received customerId={} orderId={} amount={}", req.customerId(), req.orderId(), req.amount());

        return dispatcher.submit(order)
                .doOnNext(evt -> log.info("order_submit_result customerId={} orderId={} result={} details={}",
                        evt.customerId(), evt.orderId(), evt.type(), evt.details()
                ))
                .map(evt -> {
                    if (evt.type() == OrderEventType.REJECTED_BACKPRESSURE) {
                        return ResponseEntity.status(429).body(new OrderAccepted(
                                "REJECTED_BACKPRESSURE", evt.details()
                        ));
                    }
                    return ResponseEntity.accepted().body(new OrderAccepted(
                            "ACCEPTED", "Order accepted for async processing"
                    ));
                });
    }

    @GetMapping(value = "/customers/{id}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<?> events(@PathVariable("id") String customerId) {
        return dispatcher.events(customerId);
    }

    @GetMapping("/customers/{id}/stats")
    public Mono<CustomerStatsResponse> stats(@PathVariable("id") String customerId) {
        return dispatcher.stats(customerId);
    }
}
