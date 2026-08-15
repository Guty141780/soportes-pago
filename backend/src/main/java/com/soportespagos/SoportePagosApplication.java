package com.soportespagos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SoportePagosApplication {

    public static void main(String[] args) {
        SpringApplication.run(SoportePagosApplication.class, args);
    }
}
