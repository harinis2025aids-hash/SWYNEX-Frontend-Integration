package com.fixmycampus;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FixMyCampusApplication {

    public static void main(String[] args) {
        SpringApplication.run(FixMyCampusApplication.class, args);
    }
}
