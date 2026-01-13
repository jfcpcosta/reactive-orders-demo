package io.spotny.reactiveorders;

import io.micrometer.core.instrument.MeterRegistry;
import io.spotny.reactiveorders.runtime.CustomerRegistry;
import io.spotny.reactiveorders.runtime.MetricsRecorder;
import io.spotny.reactiveorders.runtime.OrderDispatcher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    @Bean
    MetricsRecorder metricsRecorder(MeterRegistry registry) {
        return new MetricsRecorder(registry);
    }

    @Bean
    CustomerRegistry customerRegistry(MeterRegistry registry, MetricsRecorder metrics, DemoProperties props) {
        return new CustomerRegistry(props.maxBacklogPerCustomer(), props.processingDelayMs(), registry, metrics);
    }

    @Bean
    OrderDispatcher orderDispatcher(CustomerRegistry registry) {
        return new OrderDispatcher(registry);
    }
}
