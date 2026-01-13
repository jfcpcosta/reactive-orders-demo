package io.spotny.reactiveorders;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@EnableConfigurationProperties(DemoProperties.class)
@SpringBootApplication
public class Application {

    void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }

}
