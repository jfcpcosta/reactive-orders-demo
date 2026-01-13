package io.spotny.reactiveorders.domain;

public enum OrderEventType {
    ACCEPTED,
    PROCESSED,
    FAILED,
    REJECTED_BACKPRESSURE
}
