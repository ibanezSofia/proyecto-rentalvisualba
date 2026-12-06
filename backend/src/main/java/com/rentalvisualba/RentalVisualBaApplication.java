package com.rentalvisualba;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class RentalVisualBaApplication {
    public static void main(String[] args) {
        SpringApplication.run(RentalVisualBaApplication.class, args);
    }
}
