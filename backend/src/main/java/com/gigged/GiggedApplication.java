package com.gigged;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class GiggedApplication {
    public static void main(String[] args) {
        SpringApplication.run(GiggedApplication.class, args);
    }
}