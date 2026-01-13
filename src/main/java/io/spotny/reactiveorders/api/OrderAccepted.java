package io.spotny.reactiveorders.api;

public record OrderAccepted(
        String status,
        String message
) {
}
