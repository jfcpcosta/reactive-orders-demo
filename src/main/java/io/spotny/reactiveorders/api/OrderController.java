package io.spotny.reactiveorders.api;

import io.spotny.reactiveorders.domain.Order;
import io.spotny.reactiveorders.domain.OrderEventType;
import io.spotny.reactiveorders.runtime.OrderDispatcher;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping
public class OrderController {

    private final OrderDispatcher dispatcher;

    public OrderController(OrderDispatcher dispatcher) {
        this.dispatcher = dispatcher;
    }

    @PostMapping("/orders")
    public Mono<ResponseEntity<OrderAccepted>> create(@RequestBody OrderRequest req) {
        var order = new Order(req.orderId(), req.customerId(), req.amount());

        return dispatcher.submit(order)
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
}
