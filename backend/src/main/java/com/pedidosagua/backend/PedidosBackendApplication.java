package com.pedidosagua.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PedidosBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(PedidosBackendApplication.class, args);
    }
}

