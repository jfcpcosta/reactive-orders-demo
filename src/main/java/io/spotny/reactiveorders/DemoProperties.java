package io.spotny.reactiveorders;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "demo")
public record DemoProperties(
        int maxBacklogPerCustomer,
        long processingDelayMs
) {}