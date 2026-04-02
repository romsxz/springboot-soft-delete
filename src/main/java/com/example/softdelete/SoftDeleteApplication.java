package com.example.softdelete;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableJpaAuditing
public class SoftDeleteApplication {

    public static void main(String[] args) {
        SpringApplication.run(SoftDeleteApplication.class, args);
    }
}
