package com.primehaven.payment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class PrimeHavenPaymentServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PrimeHavenPaymentServiceApplication.class, args);
    }
}
